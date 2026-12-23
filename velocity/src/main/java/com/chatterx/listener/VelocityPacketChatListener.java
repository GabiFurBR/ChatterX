/*
 * This file is part of ChatterX, a fork of HuskChat, licensed under the Apache License 2.0.
 *
 *  Copyright (c) William278 <will27528@gmail.com>
 *  Copyright (c) contributors
 *  Copyright (c) ChatterX contributors
 *
 *  Modified by the ChatterX contributors (renamed and updated) from the original HuskChat source.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package com.chatterx.listener;

import com.velocitypowered.api.event.AwaitingEventExecutor;
import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.proxy.Player;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.util.concurrent.EventExecutor;
import com.chatterx.VelocityChatterX;
import com.chatterx.user.VelocityUser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * Reads chat packets before Velocity does, so ChatterX can stop a message without the proxy
 * disconnecting players for cancelling signed chat (Minecraft 1.19.1+).
 *
 * <p>Velocity does not publish its internal classes, so they are found by name at runtime. If a future
 * Velocity renames them, {@link #register()} returns {@code false} and the event listener is used instead.</p>
 */
public class VelocityPacketChatListener {

    private static final String KEY = "chatterx";
    private static final String PACKETS = "com.velocitypowered.proxy.protocol.packet.chat.";
    private static final String LEGACY_COMMAND_PREFIX = "/";

    private final VelocityChatterX plugin;
    private final PlayerListener players;
    private Internals internals;

    public VelocityPacketChatListener(@NotNull VelocityChatterX plugin, @NotNull PlayerListener players) {
        this.plugin = plugin;
        this.players = players;
    }

    /**
     * @return {@code false} when this Velocity version does not have the expected internals
     */
    public boolean register() {
        this.internals = Internals.find(VelocityPacketChatListener.class.getClassLoader());
        if (internals == null) {
            return false;
        }
        plugin.getServer().getAllPlayers().forEach(this::injectPlayer);
        this.loadListeners();
        return true;
    }

    private void loadListeners() {
        plugin.getServer().getEventManager().register(plugin, PostLoginEvent.class,
                (AwaitingEventExecutor<PostLoginEvent>) postLoginEvent -> EventTask.withContinuation(continuation -> {
                    injectPlayer(postLoginEvent.getPlayer());
                    continuation.resume();
                }));
        plugin.getServer().getEventManager().register(plugin, DisconnectEvent.class,
                (AwaitingEventExecutor<DisconnectEvent>) disconnectEvent ->
                        disconnectEvent.getLoginStatus() == DisconnectEvent.LoginStatus.CONFLICTING_LOGIN
                                ? null
                                : EventTask.async(() -> removePlayer(disconnectEvent.getPlayer())));
    }

    public void injectPlayer(@NotNull Player player) {
        final Channel channel = internals.channel(player);
        if (channel == null) {
            return;
        }
        removePlayer(player);
        channel.pipeline().addBefore(internals.handlerName(), KEY, new PlayerChannelHandler(player));
    }

    public void removePlayer(@NotNull Player player) {
        final Channel channel = internals.channel(player);
        if (channel != null && channel.pipeline().get(KEY) != null) {
            channel.pipeline().remove(KEY);
        }
    }

    /**
     * The Velocity classes and methods needed, found once by name.
     *
     * @param chatPackets     chat packet class to its {@code getMessage()} method
     * @param acknowledgement missing in some older versions
     */
    record Internals(@NotNull Method getConnection, @NotNull Method getChannel, @NotNull String handlerName,
                     @NotNull Map<Class<?>, Method> chatPackets, @Nullable Class<?> legacyChatPacket,
                     @Nullable Acknowledgement acknowledgement) {

        @Nullable
        static Internals find(@NotNull ClassLoader loader) {
            try {
                final Class<?> player = Class.forName("com.velocitypowered.proxy.connection.client.ConnectedPlayer", false, loader);
                final Method getConnection = player.getMethod("getConnection");
                final Method getChannel = getConnection.getReturnType().getMethod("getChannel");
                final String handler = (String) Class.forName("com.velocitypowered.proxy.network.Connections", false, loader)
                        .getField("HANDLER").get(null);

                final Map<Class<?>, Method> packets = new LinkedHashMap<>();
                Class<?> legacy = null;
                for (String name : new String[]{
                        "session.SessionPlayerChatPacket", // 1.19.3+
                        "keyed.KeyedPlayerChatPacket",     // 1.19 to 1.19.2
                        "legacy.LegacyChatPacket"          // before 1.19
                }) {
                    try {
                        final Class<?> packet = Class.forName(PACKETS + name, false, loader);
                        packets.put(packet, packet.getMethod("getMessage"));
                        if (name.startsWith("legacy.")) {
                            legacy = packet;
                        }
                    } catch (ReflectiveOperationException ignored) {
                        // An older or newer Velocity without this packet
                    }
                }
                return packets.isEmpty() ? null : new Internals(getConnection, getChannel, handler, packets, legacy,
                        Acknowledgement.find(loader));
            } catch (ReflectiveOperationException | ClassCastException e) {
                return null;
            }
        }

        @Nullable
        Channel channel(@NotNull Player player) {
            try {
                return (Channel) getChannel.invoke(getConnection.invoke(player));
            } catch (ReflectiveOperationException | ClassCastException e) {
                return null;
            }
        }

        /**
         * @return whether this is a packet about chat, such as a message, a command or an acknowledgement
         */
        boolean isAboutChat(@NotNull Object packet) {
            return packet.getClass().getName().startsWith(PACKETS);
        }

        /**
         * @return the text of a chat packet, or empty for any other packet and for pre-1.19 commands
         */
        @NotNull
        Optional<String> chatMessage(@NotNull Object packet) {
            final Method getMessage = chatPackets.get(packet.getClass());
            if (getMessage == null) {
                return Optional.empty();
            }
            try {
                final String message = (String) getMessage.invoke(packet);
                if (packet.getClass() == legacyChatPacket && message.startsWith(LEGACY_COMMAND_PREFIX)) {
                    return Optional.empty();
                }
                return Optional.ofNullable(message);
            } catch (ReflectiveOperationException e) {
                return Optional.empty();
            }
        }
    }

    /**
     * Players tell the server how many signed messages they have seen, and part of the count comes in chat packets.
     * When a packet does not get to the server the count still has to, or the server later disconnects the
     * player with "Chat message validation failure".
     *
     * @param getLastSeen method of the 1.19.3+ chat packet
     * @param packet      creates a packet that only has the count
     */
    record Acknowledgement(@NotNull Method getLastSeen, @NotNull Method getOffset, @NotNull Constructor<?> packet) {

        @Nullable
        static Acknowledgement find(@NotNull ClassLoader loader) {
            try {
                final Method getLastSeen = Class.forName(PACKETS + "session.SessionPlayerChatPacket", false, loader)
                        .getMethod("getLastSeenMessages");
                return new Acknowledgement(getLastSeen, getLastSeen.getReturnType().getMethod("getOffset"),
                        Class.forName(PACKETS + "ChatAcknowledgementPacket", false, loader).getConstructor(int.class));
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }

        @NotNull
        Optional<Object> of(@NotNull Object chatPacket) {
            if (!getLastSeen.getDeclaringClass().isInstance(chatPacket)) {
                return Optional.empty();
            }
            try {
                final int seen = (int) getOffset.invoke(getLastSeen.invoke(chatPacket));
                return seen > 0 ? Optional.of(packet.newInstance(seen)) : Optional.empty();
            } catch (ReflectiveOperationException e) {
                return Optional.empty();
            }
        }

    }

    private class PlayerChannelHandler extends ChannelDuplexHandler {

        private final Player player;

        PlayerChannelHandler(@NotNull Player player) {
            this.player = player;
        }

        @Override
        public void channelRead(@NotNull ChannelHandlerContext ctx, @NotNull Object packet) throws Exception {
            if (!internals.isAboutChat(packet)) {
                super.channelRead(ctx, packet);
                return;
            }

            // The server checks the time and the count of these packets, so none may overtake another: the next one
            // starts when this one has passed on, always in the thread of the connection
            final EventExecutor thread = ctx.executor();
            plugin.getPlayerTurns().run(player.getUniqueId(), () -> handle(packet)
                    .thenAcceptAsync(next -> next.ifPresent(ctx::fireChannelRead), task -> {
                        if (thread.inEventLoop()) {
                            task.run();
                        } else {
                            thread.execute(task);
                        }
                    })
                    .exceptionally(error -> {
                        plugin.log(Level.SEVERE, "Failed to handle a chat message from " + player.getUsername(), error);
                        return null;
                    }));
        }

        /**
         * @return what Velocity gets: the packet, or what must get there in its place
         */
        @NotNull
        private CompletableFuture<Optional<Object>> handle(@NotNull Object packet) {
            final Optional<String> message = internals.chatMessage(packet);
            // Velocity disconnects whoever sends characters that the game does not allow
            if (message.isEmpty() || message.get().chars().anyMatch(PlayerChannelHandler::isIllegal)) {
                return CompletableFuture.completedFuture(Optional.of(packet));
            }
            return plugin.getChatListener().ask(player, message.get()).thenApply(allowed -> {
                if (allowed.isPresent() && !players.handlePlayerChat(VelocityUser.adapt(player, plugin), allowed.get())) {
                    return Optional.of(packet);
                }
                return internals.acknowledgement() == null ? Optional.empty() : internals.acknowledgement().of(packet);
            });
        }

        private static boolean isIllegal(int character) {
            return character == '§' || character < ' ' || character == 127;
        }

    }
}

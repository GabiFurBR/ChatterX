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

import com.google.common.collect.Sets;
import com.velocitypowered.api.event.AwaitingEventExecutor;
import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.event.player.PlayerChatEvent;
import com.velocitypowered.api.proxy.Player;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import lombok.Getter;
import com.chatterx.ChatterX;
import com.chatterx.VelocityChatterX;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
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
    @Getter
    private final Set<UUID> chatterXEntries = Sets.newConcurrentHashSet();
    private Internals internals;

    public VelocityPacketChatListener(@NotNull VelocityChatterX plugin) {
        this.plugin = plugin;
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
        channel.pipeline().addBefore(internals.handlerName(), KEY, new PlayerChannelHandler(plugin, player, internals));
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
     * @param chatPackets chat packet class to its {@code getMessage()} method
     */
    record Internals(@NotNull Method getConnection, @NotNull Method getChannel, @NotNull String handlerName,
                     @NotNull Map<Class<?>, Method> chatPackets, @Nullable Class<?> legacyChatPacket) {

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
                return packets.isEmpty() ? null : new Internals(getConnection, getChannel, handler, packets, legacy);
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

    public static class PlayerChannelHandler extends ChannelDuplexHandler implements VelocityChatListener {

        private final VelocityChatterX plugin;
        private final Player player;
        private final Internals internals;

        PlayerChannelHandler(@NotNull VelocityChatterX plugin, @NotNull Player player, @NotNull Internals internals) {
            this.plugin = plugin;
            this.player = player;
            this.internals = internals;
        }

        @Override
        public void channelRead(@NotNull ChannelHandlerContext ctx, @NotNull Object packet) throws Exception {
            final Optional<String> message = internals.chatMessage(packet);
            if (message.isEmpty()) {
                super.channelRead(ctx, packet);
                return;
            }
            this.dispatchEvent(message.get())
                    .thenApply(event -> event.getResult().isAllowed() && handlePlayerChat(event))
                    .thenAccept(allowed -> {
                        if (allowed) {
                            // Netty moves this back to the channel's own thread
                            ctx.fireChannelRead(packet);
                        }
                    })
                    .exceptionally(error -> {
                        plugin.log(Level.SEVERE, "Failed to handle a chat message from " + player.getUsername(), error);
                        return null;
                    });
        }

        @NotNull
        private CompletableFuture<PlayerChatEvent> dispatchEvent(@NotNull String message) {
            return plugin.getServer().getEventManager().fire(new PlayerChatEvent(player, message));
        }

        @Override
        @NotNull
        public ChatterX plugin() {
            return plugin;
        }
    }
}

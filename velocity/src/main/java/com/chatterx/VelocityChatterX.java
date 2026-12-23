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

package com.chatterx;

import com.google.inject.Inject;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.PluginContainer;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.audience.Audience;
import com.chatterx.api.VelocityChatterXAPI;
import com.chatterx.channel.Channel;
import com.chatterx.command.ShortcutCommand;
import com.chatterx.command.VelocityCommand;
import com.chatterx.config.Channels;
import com.chatterx.config.Filters;
import com.chatterx.config.Locales;
import com.chatterx.config.Settings;
import com.chatterx.discord.DiscordHook;
import com.chatterx.event.VelocityEventProvider;
import com.chatterx.filter.ChatFilter;
import com.chatterx.getter.DataGetter;
import com.chatterx.getter.DefaultDataGetter;
import com.chatterx.getter.LuckPermsDataGetter;
import com.chatterx.listener.VelocityChatListener;
import com.chatterx.listener.VelocityPacketChatListener;
import com.chatterx.listener.VelocityPlayerListener;
import com.chatterx.message.ChatQueue;
import com.chatterx.message.PlayerTurns;
import com.chatterx.placeholders.FormatFiller;
import com.chatterx.placeholders.PAPIProxyBridgeReplacer;
import com.chatterx.user.OnlineUser;
import com.chatterx.util.Version;
import com.chatterx.user.UserCache;
import com.chatterx.user.UserCacheStore;
import com.chatterx.user.VelocityUser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

@Plugin(id = "chatterx")
@Getter
public class VelocityChatterX implements ChatterX, VelocityEventProvider {


    // Plugin version
    private final PluginContainer container;
    private final Logger logger;
    private final Path configDirectory;
    private final ProxyServer server;
    @Setter
    private volatile List<ChatFilter> filtersAndReplacers = List.of();
    private final FormatFiller formatFiller = new FormatFiller(this);
    private final ChatQueue chatQueue = new ChatQueue(this);
    private final UserCacheStore userCacheStore = new UserCacheStore(this);
    private final PlayerTurns playerTurns = new PlayerTurns();
    private final VelocityChatListener chatListener = new VelocityChatListener(this);

    // Reloaded by a command while other threads handle the chat
    @Setter
    private volatile Settings settings;
    @Setter
    private volatile Locales locales;
    @Setter
    private volatile Channels channels;
    @Setter
    private volatile Filters filterSettings;
    @Setter
    private volatile UserCache.Editor userCache;
    @Setter
    @Getter(AccessLevel.NONE)
    private volatile DiscordHook discordHook;
    private DataGetter dataGetter;

    @Inject
    public VelocityChatterX(@NotNull ProxyServer server, @NotNull org.slf4j.Logger logger,
                            @DataDirectory Path configDirectory,
                            @NotNull PluginContainer pluginContainer) {
        this.server = server;
        this.logger = logger;
        this.configDirectory = configDirectory;
        this.container = pluginContainer;
    }

    /**
     * Runs before the other plugins start, as {@link VelocityChatListener#register()} needs
     */
    @Subscribe(order = PostOrder.FIRST)
    public void onProxyStarting(@NotNull ProxyInitializeEvent event) {
        chatListener.register();
    }

    @Subscribe
    public void onProxyInitialization(@NotNull ProxyInitializeEvent event) {
        // Load the configuration, messages and filters
        if (!this.load()) {
            return;
        }

        // Load discord hook
        this.loadDiscordHook();

        // Setup player data getter
        this.dataGetter = this.<DataGetter>connect("LuckPerms", () -> new LuckPermsDataGetter())
                .orElseGet(DefaultDataGetter::new);

        // Setup PlaceholderParser
        if (getSettings().getPlaceholder().isUsePapi()) {
            connect("PAPIProxyBridge", () -> new PAPIProxyBridgeReplacer(this)).ifPresent(formatFiller::setOtherPlugins);
        }

        // Register events
        final VelocityPlayerListener players = new VelocityPlayerListener(this);
        getProxyServer().getEventManager().register(this, players);
        final boolean readPackets = getSettings().isUsePacketListening();
        if (!readPackets || !new VelocityPacketChatListener(this, players).register()) {
            if (readPackets) {
                log(Level.WARNING, "ChatterX cannot read the chat packets of this Velocity version, so players on "
                        + "Minecraft 1.19.1 or newer may be disconnected when they talk. Please update Velocity and ChatterX.");
            }
            chatListener.handleChat(players);
        }

        // Register commands & channel shortcuts
        VelocityCommand.Type.registerAll(this);
        getChannels().getChannels().forEach(channel -> channel.getShortcutCommands()
                .forEach(command -> new VelocityCommand(
                        new ShortcutCommand(command, channel.getId(), this), this
                )));
        getPlugin().log(Level.INFO, String.format("Loaded %s channels with %s associated shortcut commands",
                getChannels().getChannels().size(), getChannels().getChannels().stream()
                        .mapToInt(channel -> channel.getShortcutCommands().size()).sum()));

        VelocityChatterXAPI.register(this);

        this.checkForUpdates();
        this.warnIfHuskChatInstalled();
        log(Level.INFO, "Enabled ChatterX version " + getVersion());
    }

    @Subscribe
    public void onProxyShutdown(@NotNull ProxyShutdownEvent event) {
        this.shutdown();
    }

    @Override
    public Optional<DiscordHook> getDiscordHook() {
        return Optional.ofNullable(discordHook);
    }

    @NotNull
    @Override
    public Version getVersion() {
        return Version.fromString(container.getDescription().getVersion()
                .orElseThrow(() -> new IllegalStateException("Could not fetch plugin version from container")));
    }

    @NotNull
    @Override
    public String getPluginDescription() {
        return container.getDescription().getDescription().orElse("Unknown");
    }

    @NotNull
    @Override
    public String getPlatform() {
        return "Velocity";
    }


    @Override
    public Optional<OnlineUser> getPlayer(@NotNull UUID uuid) {
        return getProxyServer().getPlayer(uuid).map(player -> VelocityUser.adapt(player, this));
    }

    @Override
    @NotNull
    public Collection<OnlineUser> getOnlinePlayers() {
        return getProxyServer().getAllPlayers().stream()
                .map(player -> (OnlineUser) VelocityUser.adapt(player, this)).toList();
    }

    @Override
    @NotNull
    public Collection<OnlineUser> getOnlinePlayersOnServer(@NotNull OnlineUser user) {
        // The console and Discord users are in no server
        return user instanceof VelocityUser sender ? sender.getPlayer().getCurrentServer()
                .map(conn -> conn.getServer().getPlayersConnected().stream()
                        .map(player -> (OnlineUser) VelocityUser.adapt(player, this)).toList())
                .orElseGet(List::of) : List.of();
    }

    @Override
    @NotNull
    public CompletableFuture<Optional<String>> askOtherPlugins(@NotNull OnlineUser player, @NotNull String text) {
        return chatListener.ask(((VelocityUser) player).getPlayer(), text);
    }

    @Override
    @NotNull
    public CompletableFuture<Void> chatInChannel(@NotNull OnlineUser sender, @NotNull Channel channel, @NotNull String text) {
        return playerTurns.run(sender.getUuid(), () -> ChatterX.super.chatInChannel(sender, channel, text));
    }

    @Nullable
    @Override
    public InputStream getResource(@NotNull String path) {
        return getClass().getClassLoader().getResourceAsStream(path);
    }

    @Override
    public boolean isPluginPresent(@NotNull String dependency) {
        return getProxyServer().getPluginManager().getPlugin(dependency.toLowerCase(Locale.ENGLISH)).isPresent();
    }

    @NotNull
    public ProxyServer getProxyServer() {
        return server;
    }

    @Override
    public void log(@NotNull Level level, @NotNull String message, @NotNull Throwable... exceptions) {
        switch (level.getName()) {
            case "SEVERE" -> {
                if (exceptions.length > 0) {
                    logger.error(message, exceptions[0]);
                } else {
                    logger.error(message);
                }
            }
            case "WARNING" -> {
                if (exceptions.length > 0) {
                    logger.warn(message, exceptions[0]);
                } else {
                    logger.warn(message);
                }
            }
            default -> logger.info(message);
        }
    }

    @NotNull
    @Override
    public Audience getAudience(@NotNull UUID user) {
        return getProxyServer().getPlayer(user).map(player -> (Audience) player).orElse(Audience.empty());
    }

    @NotNull
    @Override
    public Audience getConsole() {
        return getProxyServer().getConsoleCommandSource();
    }

    @NotNull
    @Override
    public ChatterX getPlugin() {
        return this;
    }
}

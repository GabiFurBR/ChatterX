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

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.platform.bungeecord.BungeeAudiences;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.connection.Server;
import net.md_5.bungee.api.plugin.Plugin;
import com.chatterx.api.BungeeChatterXAPI;
import com.chatterx.command.BungeeCommand;
import com.chatterx.command.ShortcutCommand;
import com.chatterx.config.Channels;
import com.chatterx.config.Filters;
import com.chatterx.config.Locales;
import com.chatterx.config.Settings;
import com.chatterx.discord.DiscordHook;
import com.chatterx.event.BungeeEventProvider;
import com.chatterx.filter.ChatFilter;
import com.chatterx.getter.BungeePermsDataGetter;
import com.chatterx.getter.DataGetter;
import com.chatterx.getter.DefaultDataGetter;
import com.chatterx.getter.LuckPermsDataGetter;
import com.chatterx.listener.BungeeListener;
import com.chatterx.message.ChatQueue;
import com.chatterx.placeholders.FormatFiller;
import com.chatterx.placeholders.PAPIProxyBridgeReplacer;
import com.chatterx.user.BungeeUser;
import com.chatterx.user.OnlineUser;
import com.chatterx.util.Version;
import com.chatterx.user.UserCache;
import com.chatterx.user.UserCacheStore;
import org.jetbrains.annotations.NotNull;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

@Getter
public final class BungeeChatterX extends Plugin implements ChatterX, BungeeEventProvider {

    @Setter
    private volatile List<ChatFilter> filtersAndReplacers = List.of();
    private final FormatFiller formatFiller = new FormatFiller(this);
    private final ChatQueue chatQueue = new ChatQueue(this);
    private final UserCacheStore userCacheStore = new UserCacheStore(this);

    @Getter(AccessLevel.NONE)
    private BungeeAudiences audiences;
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
    @Getter(AccessLevel.NONE)
    private BungeeListener listener;

    @Override
    public void onEnable() {
        // Setup audiences
        audiences = BungeeAudiences.create(this);

        // Load the configuration, messages and filters
        if (!this.load()) {
            return;
        }


        // Load API
        BungeeChatterXAPI.register(this);

        // Setup player data getter
        this.dataGetter = this.<DataGetter>connect("LuckPerms", () -> new LuckPermsDataGetter())
                .or(() -> connect("BungeePerms", () -> new BungeePermsDataGetter()))
                .orElseGet(DefaultDataGetter::new);

        // Setup placeholder parser
        if (getSettings().getPlaceholder().isUsePapi()) {
            connect("PAPIProxyBridge", () -> new PAPIProxyBridgeReplacer(this)).ifPresent(formatFiller::setOtherPlugins);
        }

        // Setup Discord
        this.loadDiscordHook();

        // Register events
        this.listener = new BungeeListener(this);
        getProxy().getPluginManager().registerListener(this, listener);

        // Register commands & channel shortcuts
        BungeeCommand.Type.registerAll(this);
        getChannels().getChannels().forEach(channel -> channel.getShortcutCommands()
                .forEach(command -> new BungeeCommand(
                        new ShortcutCommand(command, channel.getId(), this), this
                )));

        this.checkForUpdates();
        this.warnIfHuskChatInstalled();
        log(Level.INFO, "Enabled ChatterX version " + this.getVersion());
    }

    @Override
    public void onDisable() {
        this.shutdown();
    }

    @NotNull
    @Override
    public Version getVersion() {
        return Version.fromString(getDescription().getVersion());
    }

    @NotNull
    @Override
    public String getPluginDescription() {
        return getDescription().getDescription();
    }

    @NotNull
    @Override
    public String getPlatform() {
        return ProxyServer.getInstance().getName();
    }

    @Override
    public Optional<DiscordHook> getDiscordHook() {
        return Optional.ofNullable(discordHook);
    }

    @Override
    public Optional<OnlineUser> getPlayer(@NotNull UUID uuid) {
        final ProxiedPlayer player = ProxyServer.getInstance().getPlayer(uuid);
        if (player != null) {
            return Optional.of(BungeeUser.adapt(player, this));
        } else {
            return Optional.empty();
        }
    }

    @Override
    @NotNull
    public Collection<OnlineUser> getOnlinePlayers() {
        ArrayList<OnlineUser> crossPlatform = new ArrayList<>();
        for (ProxiedPlayer player : ProxyServer.getInstance().getPlayers()) {
            crossPlatform.add(BungeeUser.adapt(player, this));
        }
        return crossPlatform;
    }

    @Override
    @NotNull
    public CompletableFuture<Optional<String>> askOtherPlugins(@NotNull OnlineUser player, @NotNull String text) {
        return CompletableFuture.completedFuture(listener.ask(((BungeeUser) player).getPlayer(), text));
    }

    @Override
    @NotNull
    public Collection<OnlineUser> getOnlinePlayersOnServer(@NotNull OnlineUser user) {
        // The console and Discord users are in no server, and a player who is joining is not in one yet
        final Server server = user instanceof BungeeUser player ? player.getPlayer().getServer() : null;
        return server == null ? List.of() : server.getInfo().getPlayers().stream()
                .map(player -> (OnlineUser) BungeeUser.adapt(player, this)).toList();
    }

    @Override
    public InputStream getResource(@NotNull String path) {
        return getResourceAsStream(path);
    }

    @Override
    @NotNull
    public Path getConfigDirectory() {
        return getDataFolder().toPath();
    }

    @Override
    public boolean isPluginPresent(@NotNull String dependency) {
        return ProxyServer.getInstance().getPluginManager().getPlugin(dependency) != null;
    }

    @Override
    public void log(@NotNull Level level, @NotNull String message, @NotNull Throwable... exceptions) {
        if (exceptions.length > 0) {
            getLogger().log(level, message, exceptions[0]);
            return;
        }
        getLogger().log(level, message);
    }


    @NotNull
    @Override
    public Audience getAudience(@NotNull UUID user) {
        return audiences.player(user);
    }

    @NotNull
    @Override
    public Audience getConsole() {
        return audiences.console();
    }

    @NotNull
    @Override
    public ChatterX getPlugin() {
        return this;
    }

}

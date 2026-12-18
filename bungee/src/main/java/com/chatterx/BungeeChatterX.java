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
import com.chatterx.placeholders.DefaultReplacer;
import com.chatterx.placeholders.PAPIProxyBridgeReplacer;
import com.chatterx.placeholders.PlaceholderReplacer;
import com.chatterx.user.BungeeUser;
import com.chatterx.user.OnlineUser;
import com.chatterx.util.Version;
import com.chatterx.user.UserCache;
import org.jetbrains.annotations.NotNull;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.*;
import java.util.logging.Level;

@Getter
public final class BungeeChatterX extends Plugin implements ChatterX, BungeeEventProvider {

    // bStats ID

    private final List<ChatFilter> filtersAndReplacers = new ArrayList<>();
    private final List<PlaceholderReplacer> placeholderReplacers = new ArrayList<>();

    @Getter(AccessLevel.NONE)
    private BungeeAudiences audiences;
    @Setter
    private Settings settings;
    @Setter
    private Locales locales;
    @Setter
    private Channels channels;
    @Setter
    private Filters filterSettings;
    @Setter
    private UserCache.Editor userCache;
    @Setter
    @Getter(AccessLevel.NONE)
    private DiscordHook discordHook;
    private DataGetter dataGetter;

    @Override
    public void onEnable() {
        // Setup audiences
        audiences = BungeeAudiences.create(this);

        // Load config files
        this.loadConfig();

        //load filters
        this.loadFilters();

        // Load API
        BungeeChatterXAPI.register(this);

        // Setup player data getter
        if (isPluginPresent("LuckPerms")) {
            this.dataGetter = new LuckPermsDataGetter();
        } else {
            if (isPluginPresent("BungeePerms")) {
                this.dataGetter = new BungeePermsDataGetter();
            } else {
                this.dataGetter = new DefaultDataGetter();
            }
        }

        // Setup placeholder parser
        this.placeholderReplacers.add(new DefaultReplacer(this));
        if (getSettings().getPlaceholder().isUsePapi() && isPluginPresent("PAPIProxyBridge")) {
            this.placeholderReplacers.add(new PAPIProxyBridgeReplacer(this));
        }

        // Setup Discord
        this.loadDiscordHook();

        // Register events
        getProxy().getPluginManager().registerListener(this, new BungeeListener(this));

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
    public Collection<OnlineUser> getOnlinePlayersOnServer(@NotNull OnlineUser user) {
        return ((BungeeUser) user).getPlayer().getServer().getInfo().getPlayers().stream()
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

    @Override
    public Optional<OnlineUser> findPlayer(@NotNull String username) {
        if (username.isEmpty()) {
            return Optional.empty();
        }

        final Optional<OnlineUser> optionalPlayer;
        if (ProxyServer.getInstance().getPlayer(username) != null) {
            final ProxiedPlayer player = ProxyServer.getInstance().getPlayer(username);
            optionalPlayer = Optional.of(BungeeUser.adapt(player, this));
        } else {
            final List<ProxiedPlayer> matchedPlayers = ProxyServer.getInstance().matchPlayer(username)
                    .stream().filter(val -> val.getName().startsWith(username)).sorted().toList();
            if (!matchedPlayers.isEmpty()) {
                optionalPlayer = Optional.of(BungeeUser.adapt(matchedPlayers.get(0), this));
            } else {
                optionalPlayer = Optional.empty();
            }
        }
        return optionalPlayer;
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

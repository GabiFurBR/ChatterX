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
import net.kyori.adventure.platform.bukkit.BukkitAudiences;
import com.chatterx.api.BukkitChatterXAPI;
import com.chatterx.command.BukkitCommand;
import com.chatterx.command.ShortcutCommand;
import com.chatterx.config.Channels;
import com.chatterx.config.Filters;
import com.chatterx.config.Locales;
import com.chatterx.config.Settings;
import com.chatterx.discord.DiscordHook;
import com.chatterx.event.BukkitEventProvider;
import com.chatterx.filter.ChatFilter;
import com.chatterx.getter.DataGetter;
import com.chatterx.getter.DefaultDataGetter;
import com.chatterx.getter.LuckPermsDataGetter;
import com.chatterx.listener.BukkitChatListener;
import com.chatterx.listener.BukkitListener;
import com.chatterx.placeholders.BukkitPlaceholderAPIReplacer;
import com.chatterx.message.ChatQueue;
import com.chatterx.placeholders.FormatFiller;
import com.chatterx.user.BukkitUser;
import com.chatterx.user.OnlineUser;
import com.chatterx.util.Version;
import com.chatterx.user.UserCache;
import com.chatterx.user.UserCacheStore;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import space.arim.morepaperlib.MorePaperLib;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

@Getter
public class BukkitChatterX extends JavaPlugin implements ChatterX, BukkitEventProvider {

    /**
     * On Paper, players and the console can already read the messages. The library that does it on Spigot needs a newer
     * Adventure than the one that an old Paper has, so it is only used where it is needed.
     */
    private static final boolean NATIVE_AUDIENCES = Audience.class.isAssignableFrom(CommandSender.class);

    private MorePaperLib morePaperLib;
    @Getter(AccessLevel.NONE)
    private BukkitAudiences audiences;
    @Setter
    private volatile List<ChatFilter> filtersAndReplacers = List.of();
    private final FormatFiller formatFiller = new FormatFiller(this);
    private final ChatQueue chatQueue = new ChatQueue(this);
    private final UserCacheStore userCacheStore = new UserCacheStore(this);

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
    private BukkitChatListener chatListener;

    @Override
    public void onEnable() {
        // Register audiences
        if (!NATIVE_AUDIENCES) {
            audiences = BukkitAudiences.create(this);
        }

        // Load morePaperLib
        this.morePaperLib = new MorePaperLib(this);

        // Load the configuration, messages and filters
        if (!this.load()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }


        // Load discord hook
        this.loadDiscordHook();

        // Setup player data getter
        this.dataGetter = this.<DataGetter>connect("LuckPerms", () -> new LuckPermsDataGetter())
                .orElseGet(DefaultDataGetter::new);

        // Setup placeholder parser
        if (getSettings().getPlaceholder().isUsePapi()) {
            connect("PlaceholderAPI", () -> new BukkitPlaceholderAPIReplacer()).ifPresent(formatFiller::setOtherPlugins);
        }

        // Register events. Plugins with the same priority run in the order in which they were registered: once the
        // server runs, the chat listener comes after those of all the others
        final BukkitListener players = new BukkitListener(this);
        getServer().getPluginManager().registerEvents(players, this);
        this.chatListener = new BukkitChatListener(this, players);
        morePaperLib.scheduling().globalRegionalScheduler()
                .run(() -> getServer().getPluginManager().registerEvents(chatListener, this));

        // Register commands & channel shortcuts
        BukkitCommand.Type.registerAll(this);
        getChannels().getChannels().forEach(channel -> channel.getShortcutCommands()
                .forEach(command -> new BukkitCommand(
                        new ShortcutCommand(command, channel.getId(), this), this
                )));

        // Register API
        BukkitChatterXAPI.register(this);

        this.checkForUpdates();
        this.warnIfHuskChatInstalled();
        log(Level.INFO, "Enabled ChatterX version " + this.getVersion());
    }

    @Override
    public void onDisable() {
        this.shutdown();
    }

    @Override
    public Optional<DiscordHook> getDiscordHook() {
        return Optional.ofNullable(discordHook);
    }

    @NotNull
    @Override
    public Version getVersion() {
        return Version.fromString(getDescription().getVersion());
    }

    @NotNull
    @Override
    public String getPluginDescription() {
        return Optional.ofNullable(getDescription().getDescription())
                .orElseThrow(() -> new IllegalStateException("Plugin description not found"));
    }

    @NotNull
    @Override
    public String getPlatform() {
        return getServer().getName();
    }

    @Override
    public Optional<OnlineUser> getPlayer(@NotNull UUID uuid) {
        return Optional.ofNullable(getServer().getPlayer(uuid))
                .map(player -> BukkitUser.adapt(player, this));
    }


    @Override
    public @NotNull Collection<OnlineUser> getOnlinePlayers() {
        return getServer().getOnlinePlayers().stream()
                .map(user -> (OnlineUser) BukkitUser.adapt(user, this))
                .toList();
    }

    @Override
    public @NotNull Collection<OnlineUser> getOnlinePlayersOnServer(@NotNull OnlineUser player) {
        return getOnlinePlayers();
    }

    @Override
    @NotNull
    public CompletableFuture<Optional<String>> askOtherPlugins(@NotNull OnlineUser player, @NotNull String text) {
        return CompletableFuture.completedFuture(chatListener.ask(((BukkitUser) player).getPlayer(), text));
    }

    @Override
    public boolean isPluginPresent(@NotNull String dependency) {
        return getServer().getPluginManager().getPlugin(dependency) != null;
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
    public CommandMap getCommandMap() {
        return morePaperLib.commandRegistration().getServerCommandMap();
    }


    @NotNull
    @Override
    public Audience getAudience(@NotNull UUID user) {
        if (!NATIVE_AUDIENCES) {
            return audiences.player(user);
        }
        final Player player = getServer().getPlayer(user);
        return player == null || !player.isOnline() ? Audience.empty() : (Audience) player;
    }

    @NotNull
    @Override
    public Audience getConsole() {
        return NATIVE_AUDIENCES ? (Audience) getServer().getConsoleSender() : audiences.console();
    }

    @Override
    @NotNull
    public Path getConfigDirectory() {
        return getDataFolder().toPath();
    }

    @NotNull
    @Override
    public BukkitChatterX getPlugin() {
        return this;
    }

}

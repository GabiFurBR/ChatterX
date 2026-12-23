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

import com.chatterx.channel.Channel;
import com.chatterx.config.ConfigProvider;
import com.chatterx.config.InvalidConfigException;
import com.chatterx.config.Settings;
import com.chatterx.discord.DiscordHook;
import com.chatterx.discord.SpicordHook;
import com.chatterx.discord.WebHook;
import com.chatterx.event.EventProvider;
import com.chatterx.filter.FilterProvider;
import com.chatterx.getter.DataGetter;
import com.chatterx.message.ChatMessage;
import com.chatterx.message.ChatQueue;
import com.chatterx.placeholders.FormatFiller;
import com.chatterx.user.OnlineUser;
import com.chatterx.util.AudiencesProvider;
import com.chatterx.util.UpdateChecker;
import com.chatterx.util.Version;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.logging.Level;

public interface ChatterX extends AudiencesProvider, ConfigProvider, FilterProvider, EventProvider {

    /**
     * Connects to Discord as the settings say, in place of what was running. The chat does not depend on it.
     */
    default void loadDiscordHook() {
        try {
            getDiscordHook().ifPresent(DiscordHook::close);
            setDiscordHook(null);
            final Settings.DiscordSettings settings = getSettings().getDiscord();
            if (settings.isEnabled()) {
                setDiscordHook(settings.getSpicord().isEnabled() && isPluginPresent("Spicord")
                        ? new SpicordHook(this) : new WebHook(this));
            }
        } catch (Throwable e) {
            log(Level.WARNING, "Could not connect to Discord, so the chat is only in the game", e);
        }
    }

    @NotNull
    FormatFiller getFormatFiller();

    @NotNull
    ChatQueue getChatQueue();

    @NotNull
    DataGetter getDataGetter();

    Optional<DiscordHook> getDiscordHook();

    void setDiscordHook(@Nullable DiscordHook discordHook);

    @NotNull
    Version getVersion();

    @NotNull
    String getPluginDescription();

    @NotNull
    String getPlatform();

    Optional<OnlineUser> getPlayer(@NotNull UUID uuid);

    /**
     * Finds an online player by name, in any case, or by the beginning of the name
     *
     * @param searcher who is looking. Players hidden from this person are not found.
     */
    @NotNull
    default Optional<OnlineUser> findPlayer(@NotNull OnlineUser searcher, @NotNull String name) {
        if (name.isBlank()) {
            return Optional.empty();
        }
        return getOnlinePlayers().stream()
                .filter(player -> player.getName().equalsIgnoreCase(name) || !player.equals(searcher)
                        && player.getName().regionMatches(true, 0, name, 0, name.length()))
                .filter(searcher::canSee)
                .min(Comparator.comparing((OnlineUser player) -> !player.getName().equals(name))
                        .thenComparing(player -> player.getName().length())
                        .thenComparing(OnlineUser::getName, String.CASE_INSENSITIVE_ORDER));
    }

    @NotNull
    Collection<OnlineUser> getOnlinePlayers();

    @NotNull
    Collection<OnlineUser> getOnlinePlayersOnServer(@NotNull OnlineUser player);

    boolean isPluginPresent(@NotNull String dependency);

    /**
     * Uses another plugin if it is installed
     *
     * @return empty if it is not installed or did not start: ChatterX goes on without it
     */
    @NotNull
    default <T> Optional<T> connect(@NotNull String dependency, @NotNull Supplier<T> connection) {
        if (!isPluginPresent(dependency)) {
            return Optional.empty();
        }
        try {
            return Optional.of(connection.get());
        } catch (Throwable e) {
            log(Level.WARNING, dependency + " is installed but did not start, so ChatterX goes on without it", e);
            return Optional.empty();
        }
    }

    /**
     * Shows the other plugins of the platform what a player wants to say, as the platform does with its own chat. They
     * can change the text or, if the player is muted, stop it.
     *
     * @return the text to say, or empty if another plugin stopped it
     */
    @NotNull
    CompletableFuture<Optional<String>> askOtherPlugins(@NotNull OnlineUser player, @NotNull String text);

    /**
     * Says something in a channel from a command, which the platform does not know to be chat
     *
     * @return completes when the message is on its way, or when it was stopped
     */
    @NotNull
    default CompletableFuture<Void> chatInChannel(@NotNull OnlineUser sender, @NotNull Channel channel, @NotNull String text) {
        // With a space before it, nobody takes "/home" for a command
        final CompletableFuture<Optional<String>> answer = sender.isPlayer()
                ? askOtherPlugins(sender, text.startsWith("/") ? " " + text : text)
                : CompletableFuture.completedFuture(Optional.of(text));
        return answer.thenAccept(allowed -> allowed.map(String::strip).filter(said -> !said.isEmpty())
                        .ifPresent(said -> new ChatMessage(channel, sender, said, this).dispatch()))
                .exceptionally(error -> {
                    log(Level.SEVERE, "Failed to handle a chat message from " + sender.getName(), error);
                    return null;
                });
    }

    @NotNull
    default UpdateChecker getUpdateChecker() {
        return new UpdateChecker(getVersion());
    }

    /**
     * Reads everything that the plugin needs to start
     *
     * @return whether it can start. If it cannot, the console says why.
     */
    default boolean load() {
        try {
            loadConfig();
            loadFilters();
            return true;
        } catch (InvalidConfigException e) {
            log(Level.SEVERE, "ChatterX did not start. " + e.getMessage() + ". Correct it and restart the server.");
            return false;
        }
    }

    /**
     * Reads the files of the owner again. If there is a mistake in one of them, everything stays as it was.
     *
     * @throws InvalidConfigException says what is wrong
     */
    default void reload() {
        loadConfigFiles();
        loadFilters();
        loadDiscordHook();
    }

    /**
     * Sends the messages that are on their way and saves what is left to save. The server is about to stop.
     */
    default void shutdown() {
        getChatQueue().close(2000);
        getUserCacheStore().close();
        getDiscordHook().ifPresent(DiscordHook::close);
    }

    default void checkForUpdates() {
        if (getSettings().isCheckForUpdates()) {
            getUpdateChecker().check().thenAccept(result -> result
                    .filter(checked -> !checked.isUpToDate())
                    .ifPresent(checked -> log(Level.WARNING, "A new version of ChatterX is available: v"
                            + checked.latest() + " (running v" + getVersion() + "). Download: "
                            + "https://modrinth.com/plugin/chatterx")));
        }
    }

    /**
     * HuskChat and ChatterX would both handle every chat message.
     */
    default void warnIfHuskChatInstalled() {
        if (isPluginPresent("HuskChat")) {
            log(Level.WARNING, "HuskChat is also installed. Remove it: both plugins would send every chat message. "
                    + "ChatterX already imported its settings the first time it started.");
        }
    }

    void log(@NotNull Level level, @NotNull String message, @NotNull Throwable... throwable);

}

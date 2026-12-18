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

import com.chatterx.config.ConfigProvider;
import com.chatterx.discord.DiscordHook;
import com.chatterx.discord.SpicordHook;
import com.chatterx.discord.WebHook;
import com.chatterx.event.EventProvider;
import com.chatterx.filter.FilterProvider;
import com.chatterx.getter.DataGetter;
import com.chatterx.placeholders.PlaceholderReplacer;
import com.chatterx.user.OnlineUser;
import com.chatterx.util.AudiencesProvider;
import com.chatterx.util.UpdateChecker;
import com.chatterx.util.Version;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public interface ChatterX extends AudiencesProvider, ConfigProvider, FilterProvider, EventProvider {

    // Initialize webhook dispatcher
    default void loadDiscordHook() {
        if (getSettings().getDiscord().isEnabled()) {
            setDiscordHook(getSettings().getDiscord().getSpicord().isEnabled() && isPluginPresent("Spicord")
                    ? new SpicordHook(this) : new WebHook(this));
        }
    }

    @NotNull
    List<PlaceholderReplacer> getPlaceholderReplacers();

    default CompletableFuture<String> replacePlaceholders(@NotNull OnlineUser player, @NotNull String message) {
        CompletableFuture<String> future = CompletableFuture.completedFuture(message);
        for (PlaceholderReplacer replacer : getPlaceholderReplacers()) {
            future = future.thenComposeAsync(toFormat -> replacer.formatPlaceholders(toFormat, player));
        }
        return future;
    }

    @NotNull
    DataGetter getDataGetter();

    Optional<DiscordHook> getDiscordHook();

    void setDiscordHook(@NotNull DiscordHook discordHook);

    @NotNull
    Version getVersion();

    @NotNull
    String getPluginDescription();

    @NotNull
    String getPlatform();

    Optional<OnlineUser> getPlayer(@NotNull UUID uuid);

    Optional<OnlineUser> findPlayer(@NotNull String username);

    @NotNull
    Collection<OnlineUser> getOnlinePlayers();

    @NotNull
    Collection<OnlineUser> getOnlinePlayersOnServer(@NotNull OnlineUser player);

    boolean isPluginPresent(@NotNull String dependency);

    @NotNull
    default UpdateChecker getUpdateChecker() {
        return new UpdateChecker(getVersion());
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

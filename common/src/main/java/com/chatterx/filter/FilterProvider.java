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

package com.chatterx.filter;

import com.chatterx.ChatterX;
import com.chatterx.channel.Channel;
import com.chatterx.config.Filters;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;

public interface FilterProvider {

    /**
     * @return the filters and replacers in use, in the order they run
     */
    @NotNull
    List<ChatFilter> getFiltersAndReplacers();

    void setFiltersAndReplacers(@NotNull List<ChatFilter> filtersAndReplacers);

    /**
     * Starts the filters and replacers of the current settings, in place of the ones that were running.
     */
    default void loadFilters() {
        final Filters settings = getPlugin().getFilterSettings();
        final List<ChatFilter> loaded = new ArrayList<>();
        // The order of the types: filters first, then replacers
        for (ChatFilter.Type type : ChatFilter.Type.values()) {
            settings.getSettings(type)
                    .filter(ChatFilter.FilterSettings::isEnabled)
                    .flatMap(filter -> startFilter(type, filter))
                    .ifPresent(loaded::add);
        }
        setFiltersAndReplacers(List.copyOf(loaded));
    }

    /**
     * @return the filter, or empty when it cannot run. The others, and the chat, go on without it
     */
    private Optional<ChatFilter> startFilter(@NotNull ChatFilter.Type type, @NotNull ChatFilter.FilterSettings settings) {
        try {
            if (!type.getDefaultSettings().getClass().isInstance(settings)) {
                throw new IllegalArgumentException("its \"type\" in filters.yml belongs to another filter");
            }
            final ChatFilter filter = type.getCreator().apply(settings);
            getPlugin().log(Level.INFO, "Loaded %s filter".formatted(type.name()));
            filter.report(getPlugin()::log);
            return Optional.of(filter);
        } catch (Throwable e) {
            getPlugin().log(Level.WARNING, "The %s filter is on, but it could not start and will not check messages: %s"
                    .formatted(type.name(), e.getMessage()), e);
            return Optional.empty();
        }
    }

    /**
     * Checks a message with every filter and, when all of them allow it, returns it with the replacers applied.
     */
    default Optional<String> filter(@NotNull OnlineUser sender, @NotNull String message,
                                    @NotNull List<ChatFilter> filters) {
        final boolean bypass = sender.hasPermission("chatterx.bypass_filters", false);
        final List<ChatFilter> passed = new ArrayList<>();
        String replaced = message;
        for (ChatFilter filter : filters) {
            if (filter.isIgnoredBy(sender)) {
                continue;
            }
            try {
                if (filter instanceof ChatFilter.ReplacerFilter replacer) {
                    replaced = replacer.replace(replaced);
                    continue;
                }
                if (bypass) {
                    continue;
                }
                if (!filter.isAllowed(sender, message)) {
                    getPlugin().getLocales().sendMessage(sender, filter.getDisallowedLocale());
                    return Optional.empty();
                }
                passed.add(filter);
            } catch (Throwable e) {
                if (filter.isFirstFailure()) {
                    getPlugin().log(Level.SEVERE, "%s failed to check a message, which was sent without it. "
                            .formatted(filter.getClass().getSimpleName())
                            + "If it fails again, this will not be repeated.", e);
                }
            }
        }

        // Only now is it known that the message will be sent
        passed.forEach(filter -> filter.onAccepted(sender, message));
        return Optional.of(replaced);
    }

    default List<ChatFilter> getChannelFilters(@NotNull Channel channel) {
        if (!channel.isFiltered()) {
            return List.of();
        }
        return getFiltersAndReplacers().stream()
                .filter(filter -> filter.getSettings().getChannels().stream()
                        .anyMatch(id -> id.equalsIgnoreCase(channel.getId())))
                .toList();
    }

    default List<ChatFilter> getMessageFilters() {
        return getFiltersAndReplacers().stream()
                .filter(filter -> filter.getSettings().isPrivateMessages())
                .toList();
    }

    default List<ChatFilter> getBroadcastFilters() {
        return getFiltersAndReplacers().stream()
                .filter(filter -> filter.getSettings().isBroadcastMessages())
                .toList();
    }

    @NotNull
    ChatterX getPlugin();

}

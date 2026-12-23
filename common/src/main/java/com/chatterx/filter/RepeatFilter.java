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

import de.exlll.configlib.Configuration;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * A {@link ChatFilter} that filters against users sending the same message too many times
 */
public class RepeatFilter extends ChatFilter {

    /**
     * Answers this short, such as "gg", "sim" or "kkkkkk", are normal more than once in a conversation
     */
    private static final int SHORT_LENGTH = 5;
    private static final int SHORT_REPETITIONS = 3;
    private final RecentMessages recentMessages;

    public RepeatFilter(@NotNull FilterSettings settings) {
        this(settings, () -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime()));
    }

    RepeatFilter(@NotNull FilterSettings settings, @NotNull LongSupplier millis) {
        super(settings);
        final RepeatFilterSettings repeat = (RepeatFilterSettings) settings;
        this.recentMessages = new RecentMessages(
                repeat.getPreviousMessagesToCheck(),
                repeat.getPeriodSeconds() > 0
                        ? TimeUnit.SECONDS.toMillis(repeat.getPeriodSeconds()) : TimeUnit.DAYS.toMillis(1),
                millis
        );
    }

    @NotNull
    public static FilterSettings getDefaultSettings() {
        return new RepeatFilterSettings();
    }

    @Override
    public boolean isAllowed(@NotNull OnlineUser player, @NotNull String message) {
        final long repetitions = recentMessages.of(player.getUuid()).stream().filter(message::equalsIgnoreCase).count();
        final boolean isShort = Laughter.shorten(message).length() <= SHORT_LENGTH;
        return repetitions < (isShort ? SHORT_REPETITIONS : 1);
    }

    @Override
    public void onAccepted(@NotNull OnlineUser player, @NotNull String message) {
        recentMessages.add(player.getUuid(), message);
    }

    @Override
    @NotNull
    public String getDisallowedLocale() {
        return "error_chat_filter_repeat";
    }

    @Override
    @NotNull
    public String getIgnorePermission() {
        return "chatterx.ignore_filters.repeat";
    }

    /**
     * Until 1.0.0, this filter was skipped with the permission of the spam filter
     */
    @Override
    public boolean isIgnoredBy(@NotNull OnlineUser sender) {
        return sender.hasPermission(getIgnorePermission(),
                sender.hasPermission("chatterx.ignore_filters.spam", false));
    }


    @Getter
    @Configuration
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static class RepeatFilterSettings extends FilterSettings {
        public int previousMessagesToCheck = 5;
        /**
         * After this time, a message can be sent again. 0 is no time limit
         */
        public int periodSeconds = 30;
    }
    
}

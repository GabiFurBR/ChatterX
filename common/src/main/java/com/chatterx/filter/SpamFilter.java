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
 * A {@link ChatFilter} that filters against users sending too many messages into the chat
 */
public class SpamFilter extends ChatFilter {

    private final int limit;
    private final RecentMessages recentMessages;

    public SpamFilter(@NotNull FilterSettings settings) {
        this(settings, () -> TimeUnit.NANOSECONDS.toMillis(System.nanoTime()));
    }

    SpamFilter(@NotNull FilterSettings settings, @NotNull LongSupplier millis) {
        super(settings);
        final SpamFilterSettings spam = (SpamFilterSettings) settings;
        this.limit = Math.max(1, spam.getMessagesPerPeriod());
        this.recentMessages = new RecentMessages(limit, TimeUnit.SECONDS.toMillis(spam.getPeriodSeconds()), millis);
    }

    @NotNull
    public static FilterSettings getDefaultSettings() {
        return new SpamFilterSettings();
    }

    @Override
    public boolean isAllowed(@NotNull OnlineUser player, @NotNull String message) {
        return recentMessages.of(player.getUuid()).size() < limit;
    }

    @Override
    public void onAccepted(@NotNull OnlineUser player, @NotNull String message) {
        recentMessages.add(player.getUuid(), message);
    }

    @Override
    @NotNull
    public String getDisallowedLocale() {
        return "error_chat_filter_spam";
    }

    @Override
    @NotNull
    public String getIgnorePermission() {
        return "chatterx.ignore_filters.spam";
    }


    @Getter
    @Configuration
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static class SpamFilterSettings extends FilterSettings {
        public int periodSeconds = 4;
        public int messagesPerPeriod = 3;
    }
    
}

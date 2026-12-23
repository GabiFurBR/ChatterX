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

/**
 * A {@link ChatFilter} that filters against players using too many caps in their message
 */
public class CapsFilter extends ChatFilter {

    public CapsFilter(FilterSettings settings) {
        super(settings);
    }

    @NotNull
    public static FilterSettings getDefaultSettings() {
        return new CapsFilterSettings();
    }

    @Override
    public boolean isAllowed(@NotNull OnlineUser player, @NotNull String message) {
        final CapsFilterSettings caps = (CapsFilterSettings) settings;
        final String text = Laughter.shorten(message);
        if (text.length() < caps.getMinimumLength()) {
            return true;
        }
        final double capitals = text.chars().filter(Character::isUpperCase).count();
        return capitals / text.length() <= caps.getMaxCapsPercentage();
    }

    @Override
    @NotNull
    public String getDisallowedLocale() {
        return "error_chat_filter_caps";
    }

    @Override
    @NotNull
    public String getIgnorePermission() {
        return "chatterx.ignore_filters.caps";
    }


    @Getter
    @Configuration
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static class CapsFilterSettings extends FilterSettings {
        /**
         * The part of the message that can be in capitals: 0.4 is 40%
         */
        public double maxCapsPercentage = 0.4d;
        /**
         * Shorter messages can be all in capitals. Laughter such as HAHAHA counts as 2 letters
         */
        public int minimumLength = 20;

        CapsFilterSettings(double maxCapsPercentage) {
            this.maxCapsPercentage = maxCapsPercentage;
        }
    }

}

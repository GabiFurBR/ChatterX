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
import lombok.Getter;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class RegexFilter extends ChatFilter {

    private final List<Pattern> patterns = new ArrayList<>();
    private final List<String> invalidPatterns = new ArrayList<>();

    public RegexFilter(@NotNull FilterSettings settings) {
        super(settings);
        for (String pattern : ((RegexFilterSettings) settings).getPatterns()) {
            try {
                patterns.add(Pattern.compile(pattern));
            } catch (PatternSyntaxException e) {
                invalidPatterns.add("%s (%s)".formatted(pattern, e.getDescription()));
            }
        }
    }

    @Override
    public boolean isAllowed(@NotNull OnlineUser sender, @NotNull String message) {
        return patterns.stream().noneMatch(pattern -> pattern.matcher(message).matches());
    }

    @Override
    void report(@NotNull BiConsumer<Level, String> console) {
        invalidPatterns.forEach(pattern -> console.accept(Level.WARNING,
                "This pattern of the REGEX filter in filters.yml is not valid and will be ignored: " + pattern));
    }

    @Override
    @NotNull
    public String getDisallowedLocale() {
        return "error_chat_filter_regex";
    }

    @Override
    @NotNull
    public String getIgnorePermission() {
        return "chatterx.ignore_filters.regex";
    }

    @NotNull
    public static FilterSettings getDefaultSettings() {
        return new RegexFilterSettings();
    }

    @Getter
    @Configuration
    public static class RegexFilterSettings extends FilterSettings {
        /**
         * Regular expressions of the messages to stop. The whole message has to match: {@code .*word.*} finds a word
         * anywhere, and {@code (?i)} at the start ignores upper and lower case
         */
        private List<String> patterns = new ArrayList<>();

        private RegexFilterSettings() {
            this.enabled = false;
        }
    }

}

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

package com.chatterx.config;

import de.exlll.configlib.Comment;
import de.exlll.configlib.Configuration;
import de.exlll.configlib.PostProcess;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.chatterx.filter.AdvertisingFilterer;
import com.chatterx.filter.ChatFilter;
import org.jetbrains.annotations.NotNull;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Class for loading and storing Chat Filters
 */
@SuppressWarnings("FieldMayBeFinal")
@Getter
@Configuration
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Filters {

    static final String CONFIG_HEADER = """
            ChatterX - Filters
            A maintained fork of HuskChat by William278
            Information: https://modrinth.com/plugin/chatterx
            Filters Help: https://github.com/GabiFurBR/ChatterX/wiki/Filters-and-Replacers""";

    // Comments inside each filter are not written to the file
    @Comment({"Filters stop messages. They act in the listed channels, when the channel has \"filtered: true\"",
            "ADVERTISING: players can send the allowed_addresses. example.net also allows play.example.net",
            "CAPS: messages with minimum_length or more can have max_caps_percentage of capitals (0.4 is 40%)",
            "SPAM: a player can send messages_per_period messages every period_seconds",
            "PROFANITY: it needs Python, see the link above",
            "REPEAT: the previous_messages_to_check cannot be sent again for period_seconds (0 for no time limit)",
            "ASCII: stops accents, emojis and every alphabet other than the English one",
            "REGEX: patterns have to match the whole message. \".*word.*\" finds a word anywhere, and",
            "\"(?i).*word.*\" finds it in capitals too"})
    private Map<ChatFilter.Type, ChatFilter.FilterSettings> filters = new EnumMap<>(Map.of(
            ChatFilter.Type.ADVERTISING, ChatFilter.Type.ADVERTISING.getDefaultSettings(),
            ChatFilter.Type.CAPS, ChatFilter.Type.CAPS.getDefaultSettings(),
            ChatFilter.Type.REPEAT, ChatFilter.Type.REPEAT.getDefaultSettings(),
            ChatFilter.Type.SPAM, ChatFilter.Type.SPAM.getDefaultSettings(),
            ChatFilter.Type.PROFANITY, ChatFilter.Type.PROFANITY.getDefaultSettings(),
            ChatFilter.Type.ASCII, ChatFilter.Type.ASCII.getDefaultSettings(),
            ChatFilter.Type.REGEX, ChatFilter.Type.REGEX.getDefaultSettings()
    ));

    @Comment({"Replacers change messages. EMOJI: a word on the left becomes the emoji on the right",
            "With \"case_insensitive: true\", :D and :d are the same"})
    private Map<ChatFilter.Type, ChatFilter.FilterSettings> replacers = new EnumMap<>(Map.of(
            ChatFilter.Type.EMOJI, ChatFilter.Type.EMOJI.getDefaultSettings()
    ));

    @PostProcess
    private void updateOldSettings() {
        filters.computeIfPresent(ChatFilter.Type.ADVERTISING,
                (type, settings) -> AdvertisingFilterer.AdvertisingFilterSettings.from(settings));
    }

    /**
     * @return the settings of a filter or replacer, or empty when it was removed from the file
     */
    @NotNull
    public Optional<ChatFilter.FilterSettings> getSettings(@NotNull ChatFilter.Type type) {
        return Optional.ofNullable(filters.get(type)).or(() -> Optional.ofNullable(replacers.get(type)));
    }

    public boolean isFilterEnabled(@NotNull ChatFilter.Type type) {
        return filters.containsKey(type) && filters.get(type).isEnabled();
    }

    public boolean isReplacerEnabled(@NotNull ChatFilter.Type type) {
        return replacers.containsKey(type) && replacers.get(type).isEnabled();
    }


}

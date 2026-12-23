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

import com.chatterx.FakeChatterX;
import com.chatterx.filter.AdvertisingFilterer;
import com.chatterx.filter.ChatFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Files written by 1.0.0 and by HuskChat 3 keep every choice, and gain the new options.
 */
public class FiltersConfigTests {

    @TempDir
    Path folder;

    @Test
    public void theFileOfTheFirstVersionKeepsItsChoices() {
        final FakeChatterX plugin = new FakeChatterX(folder).write("filters.yml", """
                filters:
                  ADVERTISING:
                    type: filter
                    enabled: false
                    channels:
                    - trade
                    private_messages: false
                    broadcast_messages: true
                  CAPS:
                    type: caps
                    enabled: true
                    channels:
                    - global
                    private_messages: true
                    broadcast_messages: false
                    max_caps_percentage: 0.7
                  ASCII:
                    type: filter
                    enabled: true
                    channels:
                    - global
                    private_messages: true
                    broadcast_messages: false
                replacers: {}
                """).start();

        final ChatFilter.FilterSettings advertising = plugin.getFilterSettings().getSettings(ChatFilter.Type.ADVERTISING)
                .orElseThrow();
        assertFalse(advertising.isEnabled());
        assertEquals(List.of("trade"), advertising.getChannels());
        assertFalse(advertising.isPrivateMessages());
        assertTrue(advertising.isBroadcastMessages());
        assertInstanceOf(AdvertisingFilterer.AdvertisingFilterSettings.class, advertising);

        final String saved = plugin.read("filters.yml");
        assertTrue(saved.contains("allowed_addresses: []"), saved);
        assertTrue(saved.contains("max_caps_percentage: 0.7"), saved);
        assertTrue(saved.contains("minimum_length: 20"), saved);
        assertTrue(plugin.getFilterSettings().isFilterEnabled(ChatFilter.Type.ASCII));
        assertFalse(saved.contains("SPAM:\r\n") || saved.contains("SPAM:\n"),
                "A filter that the owner removed does not come back");
    }

    /**
     * The options of a filter cannot have comments of their own in the file, so they are explained above all of them
     */
    @Test
    public void aNewFileHasTheFiltersInOrderAndExplainsThem() {
        final String file = new FakeChatterX(folder).start().read("filters.yml");
        assertEquals(Arrays.stream(ChatFilter.Type.values()).map(Enum::name).toList(),
                Pattern.compile("(?m)^  ([A-Z]+):").matcher(file).results().map(name -> name.group(1)).toList());

        final String comments = file.lines().filter(line -> line.startsWith("#")).collect(Collectors.joining("\n"));
        for (String option : List.of("filtered: true", "allowed_addresses", "max_caps_percentage", "minimum_length",
                "messages_per_period", "period_seconds", "previous_messages_to_check", "patterns", "\".*word.*\"",
                "(?i)", "case_insensitive")) {
            assertTrue(comments.contains(option), option + " is not in:\n" + comments);
        }
    }

}

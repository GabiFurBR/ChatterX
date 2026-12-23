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

import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import com.chatterx.channel.Channel;
import com.chatterx.command.ChatterXCommand;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The filters as a group: which ones run, in which order, and what happens when one of them fails.
 */
public class FilterProviderTests {

    private static final String SHOUTING = "ALGUEM VENDE DIAMANTE POR FAVOR";

    @TempDir
    Path folder;

    @Test
    public void reloadUsesTheNewFilters() {
        final FakeChatterX plugin = new FakeChatterX(folder).start();
        final FakeUser player = plugin.join("Alice", "lobby");
        assertEquals(Optional.empty(), say(plugin, player, SHOUTING));

        plugin.edit("filters.yml", yaml -> yaml.replace("enabled: true", "enabled: false"));
        new ChatterXCommand(plugin).onExecute(plugin.getConsoleUser(), new String[]{"reload"});

        assertEquals(Optional.of(SHOUTING), say(plugin, player, SHOUTING));
    }

    @Test
    public void filtersRunInTheSameOrderEveryTime() {
        final FakeChatterX plugin = new FakeChatterX(folder).start();
        plugin.edit("filters.yml", yaml -> yaml.replace("enabled: false", "enabled: true")
                .replaceFirst("(PROFANITY:\\s+type: profanity\\s+enabled:) true", "$1 false"));
        plugin.loadConfig();
        plugin.loadFilters();

        assertEquals(List.of("AdvertisingFilterer", "CapsFilter", "SpamFilter", "RepeatFilter", "AsciiFilter",
                        "RegexFilter", "EmojiReplacer"),
                plugin.getFiltersAndReplacers().stream().map(filter -> filter.getClass().getSimpleName()).toList());
    }

    @Test
    public void accentsAndOtherAlphabetsWorkOutOfTheBox() {
        final FakeChatterX plugin = new FakeChatterX(folder).start();

        for (String message : List.of("não", "você viu a construção?", "привет всем", "你好", "¡qué día!")) {
            assertEquals(Optional.of(message), say(plugin, plugin.join("Alice" + message.length(), "lobby"), message));
        }
    }

    @Test
    public void anAsciiFilterLeftOnIsKeptAndExplained() {
        final FakeChatterX plugin = new FakeChatterX(folder).write("filters.yml", """
                filters:
                  ASCII:
                    type: filter
                    enabled: true
                """).start();

        assertEquals(Optional.empty(), say(plugin, plugin.join("Alice", "lobby"), "não"));
        assertTrue(plugin.logs.stream().anyMatch(line -> line.contains("ASCII") && line.contains("accents")
                && line.contains("filters.yml")), plugin.logs::toString);
    }

    @Test
    public void theRepeatFilterHasItsOwnPermission() {
        final FakeChatterX plugin = new FakeChatterX(folder).start();
        final RepeatFilter repeat = new RepeatFilter(RepeatFilter.getDefaultSettings());

        assertFalse(repeat.isIgnoredBy(plugin.join("Alice", "lobby")));
        assertTrue(repeat.isIgnoredBy(plugin.join("Bob", "lobby").allow("chatterx.ignore_filters.repeat")));
        // The only one there was until 1.0.0
        assertTrue(repeat.isIgnoredBy(plugin.join("Caio", "lobby").allow("chatterx.ignore_filters.spam")));
        assertFalse(repeat.isIgnoredBy(plugin.join("Davi", "lobby").allow("chatterx.ignore_filters.spam")
                .deny("chatterx.ignore_filters.repeat")));
    }

    @Test
    public void emojiReplacerLoads() {
        final FakeChatterX plugin = new FakeChatterX(folder).start();

        assertEquals(Optional.of("oi ☺ blz"), say(plugin, plugin.join("Alice", "lobby"), "oi :) blz"));
    }

    @Test
    public void emojisWorkForOperators() {
        final FakeChatterX plugin = new FakeChatterX(folder).start();
        final FakeUser owner = plugin.join("Dona", "lobby");
        owner.operator = true;

        assertEquals(Optional.of("oi ☺ blz"), say(plugin, owner, "oi :) blz"));

        owner.allow("chatterx.ignore_filters.emoji_replacer");
        assertEquals(Optional.of("oi :) blz"), say(plugin, owner, "oi :) blz"));
    }

    @Test
    public void aMessageStoppedByOneFilterIsNotRecordedByAnother() {
        final FakeChatterX plugin = new FakeChatterX(folder).start();
        final FakeUser player = plugin.join("Alice", "lobby");
        final ChatFilter refusesOnce = new FakeFilter() {
            private boolean refused;

            @Override
            public boolean isAllowed(@NotNull OnlineUser sender, @NotNull String message) {
                final boolean allowed = refused;
                refused = true;
                return allowed;
            }
        };
        final List<ChatFilter> filters = List.of(new RepeatFilter(RepeatFilter.getDefaultSettings()), refusesOnce);

        assertEquals(Optional.empty(), plugin.filter(player, "quero comprar uma espada", filters));
        assertEquals(Optional.of("quero comprar uma espada"),
                plugin.filter(player, "quero comprar uma espada", filters));
    }

    @Test
    public void unfilteredChannelSkipsFiltersAndReplacers() {
        final FakeChatterX plugin = new FakeChatterX(folder).start();
        plugin.edit("channels.yml", yaml -> yaml.replace("filtered: true", "filtered: false"));
        plugin.loadConfig();
        plugin.loadFilters();

        assertEquals(Optional.of(SHOUTING + " :)"), say(plugin, plugin.join("Alice", "lobby"), SHOUTING + " :)"));
    }

    @Test
    public void aFilterThatCannotStartIsSkippedWithAWarning() {
        final FakeChatterX plugin = new FakeChatterX(folder).start();
        // There is no Python library in the tests, just like in most servers
        plugin.edit("filters.yml", yaml -> yaml
                .replaceFirst("(PROFANITY:\\s+type: profanity\\s+enabled:) false", "$1 true"));
        plugin.loadConfig();
        plugin.logs.clear();
        plugin.loadFilters();

        assertEquals(1, plugin.logs.stream()
                .filter(line -> line.startsWith("WARNING") && line.contains("PROFANITY")).count(), plugin.logs::toString);
        assertEquals(Optional.empty(), say(plugin, plugin.join("Alice", "lobby"), SHOUTING));
    }

    @Test
    public void aFilterWithTheSettingsOfAnotherIsSkippedWithAWarning() {
        final FakeChatterX plugin = new FakeChatterX(folder).write("filters.yml", """
                filters:
                  CAPS:
                    type: spam
                  SPAM:
                    type: spam
                """).start();

        assertEquals(List.of("SpamFilter"), plugin.getFiltersAndReplacers().stream()
                .filter(filter -> !(filter instanceof ChatFilter.ReplacerFilter))
                .map(filter -> filter.getClass().getSimpleName()).toList());
        assertTrue(plugin.logs.stream().anyMatch(line -> line.startsWith("WARNING") && line.contains("CAPS")),
                plugin.logs::toString);
    }

    @Test
    public void aFilterThatFailsDoesNotLoseTheMessage() {
        final FakeChatterX plugin = new FakeChatterX(folder).start();
        final ChatFilter broken = new FakeFilter() {
            @Override
            public boolean isAllowed(@NotNull OnlineUser sender, @NotNull String message) {
                throw new IllegalStateException("broken on purpose");
            }
        };

        assertEquals(Optional.of("oi"), plugin.filter(plugin.join("Alice", "lobby"), "oi", List.of(broken)));
        assertTrue(plugin.logs.stream().anyMatch(line -> line.contains("broken on purpose")), plugin.logs::toString);
    }

    private static Optional<String> say(@NotNull FakeChatterX plugin, @NotNull OnlineUser player,
                                        @NotNull String message) {
        final Channel global = plugin.getChannels().getChannel("global").orElseThrow();
        return plugin.filter(player, message, plugin.getChannelFilters(global));
    }

    private abstract static class FakeFilter extends ChatFilter {
        FakeFilter() {
            super(new FilterSettings());
        }

        @Override
        @NotNull
        public String getDisallowedLocale() {
            return "error_chat_filter_regex";
        }

        @Override
        @NotNull
        public String getIgnorePermission() {
            return "chatterx.ignore_filters.fake";
        }
    }

}

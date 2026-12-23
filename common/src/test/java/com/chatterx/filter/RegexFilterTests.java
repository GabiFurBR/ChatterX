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
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RegexFilterTests {

    @TempDir
    Path folder;

    @Test
    public void theWholeMessageHasToMatch() {
        final FakeChatterX plugin = withPatterns("vendo", ".*golpe.*");

        assertEquals(List.of("vendo"), stopped(plugin, "vendo", "vendo terreno", "oi"));
        assertEquals(List.of("isso é golpe sim", "golpe"), stopped(plugin, "isso é golpe sim", "golpe", "GOLPE"));
    }

    @Test
    public void anInvalidPatternIsExplainedAndTheOthersWork() {
        final FakeChatterX plugin = withPatterns("[a-z", ".*golpe.*");

        assertEquals(List.of("isso é golpe"), stopped(plugin, "oi", "isso é golpe"));
        assertEquals(1, plugin.logs.stream().filter(line -> line.startsWith("WARNING")).count(), plugin.logs::toString);
        assertTrue(plugin.logs.stream().anyMatch(line -> line.startsWith("WARNING") && line.contains("[a-z")
                && line.contains("filters.yml")), plugin.logs::toString);
    }

    private FakeChatterX withPatterns(@NotNull String... patterns) {
        return new FakeChatterX(folder).write("filters.yml", """
                filters:
                  REGEX:
                    type: regex
                    enabled: true
                    patterns: [%s]
                """.formatted(List.of(patterns).stream().map("'%s'"::formatted).collect(Collectors.joining(", ")))).start();
    }

    private static List<String> stopped(@NotNull FakeChatterX plugin, @NotNull String... messages) {
        final FakeUser player = plugin.join("Alice", "lobby");
        return List.of(messages).stream()
                .filter(message -> plugin.filter(player, message, plugin.getMessageFilters()).isEmpty())
                .toList();
    }

}

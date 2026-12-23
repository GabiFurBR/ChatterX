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

import com.chatterx.ChatterX;
import com.chatterx.Components;
import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class LocalesTests {

    private static final Pattern CODE = Pattern.compile("]\\(|[\\[\\]]|&[0-9a-fk-or]|#[0-9a-f]{6}|_text=|_command=|%\\d%");

    @TempDir
    Path folder;

    @NotNull
    static List<String> languages() {
        return Locales.LANGUAGES;
    }

    @ParameterizedTest
    @MethodSource("languages")
    public void everyLanguageHasEveryMessage(String language) {
        final Map<String, String> english = builtIn("en-gb");
        final Map<String, String> messages = builtIn(language);
        assertEquals(english.keySet(), messages.keySet());
        messages.forEach((id, message) -> {
            assertFalse(message.isBlank(), id);
            assertEquals(placeholders(english.get(id)), placeholders(message), id);
        });
    }

    @ParameterizedTest
    @MethodSource("languages")
    public void noCodeIsShown(String language) {
        final FakeChatterX plugin = new FakeChatterX(folder).write("config.yml", "language: " + language + "\n").start();
        final FakeUser alice = plugin.join("Alice", "lobby");
        builtIn(language).keySet().forEach(id -> {
            alice.forget();
            plugin.getLocales().sendMessage(alice, id, "um", "dois");
            assertEquals(1, alice.received().size(), id);
            assertFalse(CODE.matcher(alice.texts().get(0)).find(), () -> id + " -> " + alice.texts().get(0));
            assertEquals(List.of(), Components.actions(alice.received().get(0)).stream()
                    .filter(action -> action.startsWith("hover") && CODE.matcher(action).find()).toList(), id);
        });
        alice.forget();
        plugin.getLocales().sendMessage(alice, "error_no_channel");
        final List<String> actions = Components.actions(alice.received().get(0));
        assertEquals(2, actions.size(), actions::toString);
        assertEquals("suggest_command=/channel", actions.get(0).strip());
        assertTrue(actions.get(1).startsWith("hover ") && actions.get(1).length() > "hover ".length(), actions::toString);
    }

    @ParameterizedTest
    @ValueSource(strings = {"PT_BR", "pt-BR", "Pt_br", "' pt-br '"})
    public void aLanguageCanBeWrittenInOtherWays(String language) {
        final FakeChatterX plugin = new FakeChatterX(folder).write("config.yml", "language: " + language + "\n").start();
        assertEquals("e", plugin.getLocales().getRawLocale("list_conjunction"));
        assertTrue(Files.exists(plugin.getConfigDirectory().resolve("messages-pt-br.yml")));
        assertEquals(List.of(), warnings(plugin));
    }

    @ParameterizedTest
    @ValueSource(strings = {"klingon", "en|gb", "pt:br", "?"})
    public void anUnknownLanguageIsExplained(String language) {
        final FakeChatterX plugin = new FakeChatterX(folder).write("config.yml", "language: '" + language + "'\n").start();
        assertEquals("and", plugin.getLocales().getRawLocale("list_conjunction"));
        assertEquals(1, warnings(plugin).size(), plugin.logs::toString);
        assertTrue(warnings(plugin).get(0).contains(language) && warnings(plugin).get(0).contains("pt-br"),
                plugin.logs::toString);
    }

    @Test
    public void theOwnerCanAddALanguage() {
        final FakeChatterX plugin = new FakeChatterX(folder).write("config.yml", "language: Pirata\n")
                .write("messages-Pirata.yml", "locales:\n  list_conjunction: 'arr'\n").start();
        assertEquals("arr", plugin.getLocales().getRawLocale("list_conjunction"));
        assertEquals(List.of(), warnings(plugin));
        // What is missing is in English
        assertEquals(builtIn("en-gb").get("error_no_permission"), plugin.getLocales().getRawLocale("error_no_permission"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"locales: {}\n", "locales:\n", "other: 1\n", "locales:\n  list_conjunction: 'dan'\n"})
    public void missingMessagesComeFromTheLanguage(String file) {
        // The first version wrote an empty file for Indonesian
        final FakeChatterX plugin = new FakeChatterX(folder).write("config.yml", "language: id-id\n")
                .write("messages-id-id.yml", file).start();
        assertEquals(builtIn("id-id"), messages(plugin));
        assertEquals(file, plugin.read("messages-id-id.yml"), "The file of the owner is not changed");
    }

    @ParameterizedTest
    @ValueSource(strings = {"''", "", "' '"})
    public void aMessageLeftEmptyIsNotSent(String empty) {
        final FakeChatterX plugin = new FakeChatterX(folder).write("messages-en-gb.yml",
                "locales:\n  channel_switched: " + empty + "\n  list_conjunction: 'and'\n").start();
        final FakeUser alice = plugin.join("Alice", "lobby");
        plugin.getLocales().sendMessage(alice, "channel_switched", "global");
        assertEquals(List.of(), alice.texts());
    }

    @NotNull
    private static Map<String, String> messages(@NotNull FakeChatterX plugin) {
        final Map<String, String> messages = new TreeMap<>();
        builtIn("en-gb").keySet().forEach(id -> messages.put(id, plugin.getLocales().getRawLocale(id)));
        assertEquals(plugin.getLocales().locales.keySet(), messages.keySet());
        return messages;
    }

    @NotNull
    private static Map<String, String> builtIn(@NotNull String language) {
        return ConfigFiles.LOCALES.read(ChatterX.class.getClassLoader()
                .getResourceAsStream("locales/" + language + ".yml")).locales;
    }

    @NotNull
    private static List<String> placeholders(@NotNull String message) {
        return Pattern.compile("%\\d%").matcher(message).results().map(result -> result.group()).sorted().distinct()
                .toList();
    }

    @NotNull
    private static List<String> warnings(@NotNull FakeChatterX plugin) {
        return plugin.logs.stream().filter(line -> !line.startsWith("INFO")).toList();
    }

}

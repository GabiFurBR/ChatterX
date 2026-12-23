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

package com.chatterx.command;

import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import com.chatterx.user.ConsoleUser;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ShortcutCommandTests {

    @TempDir
    Path folder;
    private FakeChatterX plugin;
    private FakeUser alice;
    private FakeUser bob;

    @BeforeEach
    public void startPlugin() {
        plugin = new FakeChatterX(folder).write("filters.yml", "filters: {}\nreplacers: {}\n").start();
        alice = plugin.join("Alice", "lobby");
        bob = plugin.join("Bob", "survival");
    }

    @Test
    public void itIsSaidInTheChannelOfTheShortcut() {
        say("oi", "gente");

        assertEquals(List.of("[G] Alice: oi gente"), bob.texts());
        assertEquals(List.of("Alice: oi gente"), plugin.asked);
        assertEquals(Optional.empty(), plugin.getUserCache().getPlayerChannel(alice.getUuid()));
    }

    @Test
    public void aPlayerStoppedByAnotherPluginSaysNothing() {
        plugin.otherPlugins = text -> Optional.empty();
        say("estou", "mutado");

        assertEquals(List.of(), bob.texts());
        assertEquals(List.of(), alice.texts());
        assertEquals(List.of(), plugin.logs.stream().filter(line -> line.contains("mutado")).toList());
    }

    @Test
    public void anotherPluginCanChangeTheText() {
        plugin.otherPlugins = text -> Optional.of(text.replace("feio", "bonito"));
        say("dia", "feio");

        assertEquals(List.of("[G] Alice: dia bonito"), bob.texts());
    }

    @Test
    public void aTextWithASlashIsNeverACommand() {
        say("/home", "e", "sucesso");

        assertEquals(List.of("[G] Alice: /home e sucesso"), bob.texts());
        // Neither the server nor other plugins take it for a command
        assertEquals(List.of("Alice:  /home e sucesso"), plugin.asked);
    }

    @Test
    public void nothingIsSaidWhenNoTextIsLeft() {
        plugin.otherPlugins = text -> Optional.of("  ");
        say("oi");

        assertEquals(List.of(), bob.texts());
    }

    @Test
    public void theConsoleHasNoChatToAskAbout() {
        plugin.otherPlugins = text -> Optional.empty();
        global().execute(ConsoleUser.wrap(plugin), new String[]{"oi"});
        plugin.settle();

        assertEquals(List.of("[G] [CONSOLE]: oi"), bob.texts());
        assertEquals(List.of(), plugin.asked);
    }

    private void say(@NotNull String... words) {
        global().execute(alice, words);
        plugin.settle();
    }

    @NotNull
    private ShortcutCommand global() {
        return new ShortcutCommand("g", "global", plugin);
    }

}

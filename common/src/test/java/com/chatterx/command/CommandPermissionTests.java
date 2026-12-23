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
import com.chatterx.user.ConsoleUser;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CommandPermissionTests {

    private static final String NO_PERMISSION = "Error: You do not have permission to execute that command.";

    @TempDir
    Path folder;
    private FakeChatterX plugin;
    private FakeUser alice;
    private FakeUser bob;

    @BeforeEach
    public void startPlugin() {
        plugin = new FakeChatterX(folder).write("filters.yml", "filters: {}\nreplacers: {}\n").start();
        alice = plugin.join("Alice", "lobby");
        bob = plugin.join("Bob", "lobby");
    }

    @Test
    public void aCommandForStaffNeedsPermission() {
        for (CommandBase command : List.of(new BroadcastCommand(plugin), new SocialSpyCommand(plugin),
                new LocalSpyCommand(plugin), new ChatterXCommand(plugin))) {
            bob.forget();
            run(command, bob, "oi");
            assertEquals(List.of(NO_PERMISSION), bob.texts(), command.getName());
            assertEquals(List.of(), command.suggest(bob, new String[]{""}), command.getName());
            assertFalse(command.canUse(bob), command.getName());
        }
        assertEquals(List.of(), alice.texts());
        assertFalse(plugin.getUserCache().isSocialSpying(bob));
    }

    @Test
    public void whoHasThePermissionRunsTheCommand() {
        run(new BroadcastCommand(plugin), bob.allow("chatterx.command.broadcast"), "oi");
        run(new BroadcastCommand(plugin), ConsoleUser.wrap(plugin), "tchau");
        alice.operator = true;
        run(new BroadcastCommand(plugin), alice, "voltei");
        assertEquals(List.of("[Broadcast] oi", "[Broadcast] tchau", "[Broadcast] voltei"), alice.texts());
        assertEquals(6, new SocialSpyCommand(plugin).suggest(alice, new String[]{"d"}).size());
    }

    @Test
    public void anOperatorCanBeDenied() {
        alice.operator = true;
        run(new BroadcastCommand(plugin), alice.deny("chatterx.command.broadcast"), "oi");
        assertEquals(List.of(NO_PERMISSION), alice.texts());
    }

    @ParameterizedTest
    @ValueSource(strings = {"chatterx.command.broadcast", "chatterx.command.anuncio", "huskchat.command.broadcast",
            "huskchat.command.anuncio"})
    public void aRenamedCommandKeepsThePermissionOfTheWiki(String permission) {
        plugin.edit("config.yml", config -> config.replace("- /broadcast", "- /Anuncio")).start();
        run(new BroadcastCommand(plugin), bob.allow(permission), "oi");
        assertEquals(List.of("[Broadcast] oi"), bob.texts());
    }

    @ParameterizedTest
    @ValueSource(strings = {"chatterx.command.msg", "chatterx.command.conversar"})
    public void aRenamedCommandCanBeDeniedByBothNames(String permission) {
        plugin.edit("config.yml", config -> config.replace("- /msg", "- /conversar")).start();
        run(new MessageCommand(plugin), bob.deny(permission), "Alice", "oi");
        assertEquals(List.of(NO_PERMISSION), bob.texts());
    }

    @Test
    public void theNameInTheConfigurationComesFirst() {
        plugin.edit("config.yml", config -> config.replace("- /msg", "- /conversar")).start();
        bob.deny("chatterx.command.msg").allow("chatterx.command.conversar");
        run(new MessageCommand(plugin), bob, "Alice", "oi");
        assertEquals(List.of("You → Alice: oi"), bob.texts());
    }

    @Test
    public void answeringCanBeDenied() {
        run(new MessageCommand(plugin), alice, "Bob", "oi");
        run(new ReplyCommand(plugin), bob.deny("chatterx.command.msg.reply"), "oi");
        assertEquals(List.of("Alice → You: oi", NO_PERMISSION), bob.texts());
    }

    @Test
    public void aShortcutObeysThePermissionOfTheChannel() {
        final CommandBase staff = new ShortcutCommand("/sc", "staff", plugin);
        run(staff, bob, "oi");
        run(staff, bob.deny("chatterx.channel.staff.send"), "oi");
        assertEquals(List.of("Error: You do not have permission to talk in staff chat.", NO_PERMISSION),
                bob.texts());
        run(staff, alice.allow("chatterx.channel.staff.send"), "oi");
        assertEquals(List.of("[Staff] Alice: oi"), alice.texts());
        assertTrue(new ShortcutCommand("/g", "global", plugin).canUse(bob));
    }

    @Test
    public void spacesAreNotAMessage() {
        run(new MessageCommand(plugin), bob, "Alice", "");
        run(new ReplyCommand(plugin), bob, "", " ");
        run(new BroadcastCommand(plugin), alice.allow("chatterx.command.broadcast"), "");
        run(new ShortcutCommand("/l", "local", plugin), alice, "");
        assertEquals(List.of("Error: Incorrect syntax. Usage: /msg <player(s)> <message>",
                "Error: Incorrect syntax. Usage: /reply <message>"), bob.texts());
        assertEquals("Error: Incorrect syntax. Usage: /broadcast <message>", alice.texts().get(0));
        assertEquals("local", plugin.getUserCache().getPlayerChannel(alice.getUuid()).orElseThrow());
    }

    @Test
    public void onlyTheConsoleWritesMoreThanFitsInTheChatOfTheGame() {
        final String[] words = "word ".repeat(2000).split(" ");
        run(new ShortcutCommand("/g", "global", plugin), alice, words);
        run(new MessageCommand(plugin), alice, "Bob", "a".repeat(30_000));
        assertEquals(List.of("[G] Alice: " + "word ".repeat(51) + "w", "Alice → You: " + "a".repeat(252)), bob.texts());

        bob.forget();
        run(new BroadcastCommand(plugin), ConsoleUser.wrap(plugin), words);
        assertTrue(bob.texts().get(0).endsWith("word ".repeat(2000).strip()));
    }

    private void run(@NotNull CommandBase command, @NotNull OnlineUser player, @NotNull String... args) {
        command.execute(player, args);
        plugin.settle();
    }

}

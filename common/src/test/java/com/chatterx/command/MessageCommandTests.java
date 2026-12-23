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
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class MessageCommandTests {

    @TempDir
    Path folder;
    private FakeChatterX plugin;
    private FakeUser alice;
    private FakeUser bob;
    private FakeUser carol;

    @BeforeEach
    public void startPlugin() {
        plugin = new FakeChatterX(folder).write("filters.yml", "filters: {}\nreplacers: {}\n").start();
        alice = plugin.join("Alice", "lobby");
        bob = plugin.join("Bob", "lobby");
        carol = plugin.join("carol", "survival");
    }

    @Test
    public void namesAreCompleted() {
        assertEquals(List.of("Bob", "carol"), complete(""));
        assertEquals(List.of("Bob"), complete("b"));
        assertEquals(List.of("carol"), complete("CA"));
        assertEquals(List.of(), complete("al"));
        assertEquals(List.of("Bob", "carol"), new MessageCommand(plugin).suggest(alice, new String[0]));
        assertEquals(List.of(), new MessageCommand(plugin).suggest(alice, new String[]{"Bob", ""}));
    }

    @Test
    public void namesAreCompletedAfterAComma() {
        plugin.join("Dave", "lobby");
        assertEquals(List.of(",Bob", ",carol", ",Dave"), complete(","));
        assertEquals(List.of("Bob,carol", "Bob,Dave"), complete("Bob,"));
        assertEquals(List.of("bob,carol"), complete("bob,c"));
        assertEquals(List.of("Bob,carol,Dave"), complete("Bob,carol,"));
        assertEquals(List.of(), complete("Bob,b"));
        assertEquals(List.of(), complete("Bob,a"));
    }

    @Test
    public void hiddenPlayersAreNotSuggested() {
        alice.hide(bob);
        assertEquals(List.of("carol"), complete(""));
        assertEquals(List.of("carol,Bob"), new MessageCommand(plugin).suggest(plugin.join("Dave", "lobby"),
                new String[]{"carol,B"}));
    }

    @Test
    public void aMessageWithoutTextShowsHowToUseTheCommand() {
        new MessageCommand(plugin).execute(alice, new String[]{"Bob"});
        assertEquals(List.of("Error: Incorrect syntax. Usage: /msg <player(s)> <message>"), alice.texts());
    }

    @Test
    public void leavingAGroupTakesYouOutOfTheAnswers() {
        tell(alice, "Bob,carol", "oi");
        leave(bob);
        assertEquals("Removed you from the group message between: Alice and carol", bob.texts().get(1));

        reply(carol, "ainda ai?");
        assertEquals(2, bob.texts().size());
        assertEquals("carol → You: ainda ai?", alice.texts().get(1));
        reply(bob, "oi");
        assertEquals("Error: There is nobody who has sent you a message to reply to!", bob.texts().get(2));
        leave(bob);
        assertEquals("Error: You have not yet sent or received group messages.", bob.texts().get(3));
    }

    @Test
    public void aGroupCanBeLeftWhenNobodyElseIsOnline() {
        plugin.join("Dave", "lobby");
        tell(alice, "Bob,carol,Dave", "oi");
        plugin.quit(alice);
        plugin.quit(carol);
        leave(bob);
        assertEquals("Removed you from the group message between: Alice, carol and Dave", bob.texts().get(1));

        plugin.quit(bob);
        reply(plugin.join("Dave", "lobby"), "oi");
    }

    @Test
    public void onlyAGroupCanBeLeft() {
        leave(alice);
        tell(alice, "Bob", "oi");
        leave(alice);
        assertEquals(List.of("Error: You have not yet sent or received group messages.", "You → Bob: oi",
                "Error: The last message you received was not a group message."), alice.texts());
    }

    @NotNull
    private List<String> complete(@NotNull String names) {
        return new MessageCommand(plugin).suggest(alice, new String[]{names});
    }

    private void tell(@NotNull FakeUser sender, @NotNull String names, @NotNull String message) {
        new MessageCommand(plugin).execute(sender, (names + " " + message).split(" "));
        plugin.settle();
    }

    private void reply(@NotNull FakeUser sender, @NotNull String message) {
        new ReplyCommand(plugin).execute(sender, message.split(" "));
        plugin.settle();
    }

    private void leave(@NotNull FakeUser player) {
        new OptOutMessageCommand(plugin).execute(player, new String[0]);
    }

}

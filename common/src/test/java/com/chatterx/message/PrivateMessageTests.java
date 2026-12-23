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

package com.chatterx.message;

import com.chatterx.Components;
import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import com.chatterx.command.MessageCommand;
import com.chatterx.command.ReplyCommand;
import com.chatterx.user.ConsoleUser;
import com.chatterx.user.OnlineUser;
import com.chatterx.user.UserCache.SpyColor;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PrivateMessageTests {

    private static final String NOT_FOUND = "Error: Could not find the specified player; are they online?";
    private static final String NOBODY_FOUND = "Error: Could not find any of the specified players; are they online?";
    private static final String TO_YOURSELF = "Error: You can't message yourself!";
    private static final String BYPASS = "chatterx.command.socialspy.bypass";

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

    @ParameterizedTest
    @ValueSource(strings = {"Ninguem", ",Ninguem", "Ninguem,", ",", ",,"})
    public void aNameThatNobodyHasIsNotFound(String names) {
        tell(alice, names, "oi");
        assertEquals(List.of(NOT_FOUND), alice.texts());
        assertEquals(List.of(), bob.texts());
    }

    @Test
    public void aGroupThatNobodyIsInIsNotFound() {
        tell(alice, "Ninguem,Nada", "oi");
        assertEquals(List.of(NOBODY_FOUND), alice.texts());
    }

    @Test
    public void nobodyWritesToThemselves() {
        tell(alice, "Alice", "oi");
        tell(alice, "alice,ALICE", "oi");
        assertEquals(List.of(TO_YOURSELF, TO_YOURSELF), alice.texts());
    }

    @Test
    public void whoWritesIsNotPartOfTheGroup() {
        tell(alice, "Alice,Bob,bob", "oi");
        assertEquals(List.of("You → Bob: oi"), alice.texts());
        assertEquals(List.of("Alice → You: oi"), bob.texts());
    }

    @ParameterizedTest
    @CsvSource({"al, Alan", "ALICE, Alice", "Alic, Alice", "alici, Alicia", ".st, .Steve", "ALAN, Alan"})
    public void aNameCanBeWrittenInAnyCaseOrOnlyBegun(String written, String found) {
        for (String name : List.of("Alicia", "Alan", "alanis", ".Steve")) {
            plugin.join(name, "lobby");
        }
        tell(bob, written, "oi");
        assertEquals(List.of("You → " + found + ": oi"), bob.texts());
    }

    @Test
    public void thePlayerWithExactlyThatNameComesFirst() {
        plugin.join("Ana", "lobby");
        plugin.join("ana", "lobby");
        tell(bob, "ana", "oi");
        tell(bob, "Ana", "oi");
        assertEquals(List.of("You → ana: oi", "You → Ana: oi"), bob.texts());
    }

    @Test
    public void theBeginningOfYourOwnNameFindsSomeoneElse() {
        plugin.join("Alicia", "lobby");
        tell(alice, "ali", "oi");
        assertEquals(List.of("You → Alicia: oi"), alice.texts());
    }

    @Test
    public void aHiddenPlayerIsNotFound() {
        plugin.join("Bobby", "survival");
        alice.hide(bob);
        tell(alice, "Bob", "oi");
        assertEquals(List.of("You → Bobby: oi"), alice.texts());
        assertEquals(List.of(), bob.texts());
    }

    @Test
    public void aHiddenPlayerCanBeAnswered() {
        alice.hide(bob);
        tell(bob, "Alice", "psiu");
        reply(alice, "oi?");
        reply(alice, "quem?");
        assertEquals(List.of("You → Alice: psiu", "Alice → You: oi?", "Alice → You: quem?"), bob.texts());
    }

    @Test
    public void whoHidesAfterTheConversationIsNotGivenAway() {
        tell(bob, "Alice", "tchau");
        alice.hide(bob);
        alice.forget();
        reply(alice, "voce saiu?");
        assertEquals(List.of("Error: The last person you messaged is no longer online."), alice.texts());
        assertEquals(1, bob.texts().size());
    }

    @Test
    public void everyoneInTheGroupIsAnswered() {
        final FakeUser carol = plugin.join("Carol", "survival");
        final FakeUser dave = plugin.join("Dave", "survival");
        tell(alice, "Bob,Carol,Dave", "oi");
        assertEquals(List.of("You → Bob₍₊₂₎: oi"), alice.texts());
        assertEquals(List.of("Alice → You₍₊₂₎: oi"), carol.texts());
        assertTrue(Components.actions(alice.received().get(0)).contains("hover BobCarolDave"),
                () -> Components.actions(alice.received().get(0)).toString());

        plugin.quit(bob);
        reply(dave, "opa");
        assertEquals("You → Alice₍₊₁₎: opa", dave.texts().get(1));
        assertEquals("Dave → You₍₊₁₎: opa", alice.texts().get(1));
        assertEquals("Dave → You₍₊₁₎: opa", carol.texts().get(1));
    }

    @Test
    public void namesAreShownAsTheyAre() {
        final FakeUser name = plugin.join("Bob__o__", "lobby");
        tell(alice, "Bob__o__,Bob", "oi");
        assertEquals(List.of("You → Bob__o__₍₊₁₎: oi"), alice.texts());
        assertEquals(List.of("Alice → You₍₊₁₎: oi"), name.texts());
        reply(name, "oi");
        assertEquals("Bob__o__ → You₍₊₁₎: oi", alice.texts().get(1));
    }

    @Test
    public void theMessageIsWhiteAndOnlyFormattedWithPermission() {
        tell(alice, "Bob", "oi &c[x](run_command=/op Alice)");
        final String text = "oi &c[x](run_command=/op Alice)";
        assertEquals("white", String.valueOf(Components.find(alice.received().get(0), text).color()));
        assertEquals("white", String.valueOf(Components.find(bob.received().get(0), text).color()));
        assertEquals(List.of(), bob.clicks());

        alice.allow("chatterx.formatted_chat");
        tell(alice, "Bob", "&cvermelho");
        assertEquals("red", String.valueOf(Components.find(bob.received().get(1), "vermelho").color()));
    }

    @Test
    public void aSocialSpySeesTheConversationOnce() {
        final FakeUser spy = spy("Spy");
        final FakeUser carol = plugin.join("Carol", "survival");
        tell(alice, "Bob", "segredo");
        tell(alice, "Bob,Carol", "&csegredo");
        assertEquals(List.of("[Spy] Alice → Bob: segredo", "[Spy] Alice → Bob ₍₊₁₎: &csegredo"), spy.texts());
        assertEquals("dark_gray", String.valueOf(Components.find(spy.received().get(0), "segredo").color()));
        assertEquals(List.of("suggest_command=/msg Bob,Carol "), spy.clicks());
        assertEquals(List.of("Alice → You₍₊₁₎: &csegredo"), carol.texts());
    }

    @Test
    public void aSpyInTheConversationDoesNotSeeItTwice() {
        final FakeUser spy = spy("Spy");
        tell(alice, "Bob,Spy", "oi");
        tell(spy, "Bob", "oi");
        assertEquals(List.of("Alice → You₍₊₁₎: oi", "You → Bob: oi"), spy.texts());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Alice", "Bob", "Carol"})
    public void anyoneInTheConversationCanKeepItFromSpies(String privatePlayer) {
        final FakeUser spy = spy("Spy");
        final FakeUser carol = plugin.join("Carol", "survival");
        List.of(alice, bob, carol).stream().filter(player -> player.getName().equals(privatePlayer))
                .forEach(player -> player.allow(BYPASS));
        tell(alice, "Bob,Carol", "segredo");
        assertEquals(List.of(), spy.texts());
        assertEquals(1, carol.texts().size());
    }

    @Test
    public void aSpyWhoLostThePermissionStopsSpying() {
        final FakeUser spy = spy("Spy").deny("chatterx.command.socialspy");
        tell(alice, "Bob", "segredo");
        assertEquals(List.of(), spy.texts());
        spy.allow("chatterx.command.socialspy");
        tell(alice, "Bob", "segredo");
        assertEquals(List.of(), spy.texts());
    }

    @Test
    public void anotherPluginCanChangeEverything() {
        final FakeUser carol = plugin.join("Carol", "survival");
        plugin.onPrivateMessage = event -> {
            event.setMessage("mudou");
            event.setRecipients(List.of(carol));
        };
        tell(alice, "Bob", "oi");
        assertEquals(List.of("You → Carol: mudou"), alice.texts());
        assertEquals(List.of("Alice → You: mudou"), carol.texts());

        plugin.onPrivateMessage = event -> {
        };
        reply(carol, "recebi");
        assertEquals("Carol → You: recebi", alice.texts().get(1));
        assertEquals(List.of(), bob.texts());
    }

    @Test
    public void anotherPluginCanCancel() {
        plugin.onPrivateMessage = event -> event.setCancelled(true);
        tell(alice, "Bob", "oi");
        plugin.onPrivateMessage = event -> event.setRecipients(List.of());
        tell(alice, "Bob", "oi");
        assertEquals(List.of(), alice.texts());
        assertEquals(List.of(), bob.texts());
        assertEquals(List.of(), plugin.logs);
    }

    @Test
    public void theConsoleTakesPart() {
        tell(ConsoleUser.wrap(plugin), "Bob", "aviso");
        assertEquals(List.of("[CONSOLE] → You: aviso"), bob.texts());
        reply(bob, "certo");
        tell(alice, "[console]", "oi");
        assertEquals(List.of("You → Bob: aviso", "Bob → You: certo", "Alice → You: oi"), plugin.console);
    }

    @Test
    public void theLogHasEveryName() {
        plugin.join("$1Bob\\", "lobby");
        tell(alice, "Bob,$1Bob\\", "custa $5");
        assertEquals(List.of("INFO [MSG] [Alice -> Bob, $1Bob\\]: custa $5"), plugin.logs);
    }

    @Test
    public void aGroupHasALimit() {
        plugin.edit("config.yml", config -> config.replace("max_size: 10", "max_size: 1")).start();
        plugin.join("Carol", "lobby");
        tell(alice, "Bob,Carol", "oi");
        tell(alice, "Bob,Alice", "oi");
        assertEquals(List.of("Error: You can only send messages to a maximum of 1 people at once.", "You → Bob: oi"),
                alice.texts());
    }

    @Test
    public void groupsCanBeTurnedOff() {
        plugin.edit("config.yml", config -> config.replaceFirst("(?s)(\\n  group_messages:.*?enabled: )true", "$1false")).start();
        tell(alice, "Bob,Ninguem", "oi");
        tell(alice, "Bob,", "oi");
        assertEquals(List.of("Error: You cannot send messages to multiple people.", "You → Bob: oi"), alice.texts());
    }

    @Test
    public void aRestrictedServerHasNoPrivateMessages() {
        plugin.edit("config.yml", config -> config.replaceFirst("(\\n  restricted_servers: )\\[]", "$1[Lobby]")).start();
        tell(alice, "Bob", "oi");
        assertEquals(List.of("Error: You cannot message players from this server."), alice.texts());
        assertEquals(List.of(), bob.texts());
    }

    @NotNull
    private FakeUser spy(@NotNull String name) {
        final FakeUser spy = plugin.join(name, "survival").allow("chatterx.command.socialspy");
        plugin.editUserCache(cache -> cache.setSocialSpy(spy, SpyColor.DEFAULT_SPY_COLOR));
        return spy;
    }

    private void tell(@NotNull OnlineUser sender, @NotNull String names, @NotNull String message) {
        new MessageCommand(plugin).execute(sender, (names + " " + message).split(" "));
        plugin.settle();
    }

    private void reply(@NotNull OnlineUser sender, @NotNull String message) {
        new ReplyCommand(plugin).execute(sender, message.split(" "));
        plugin.settle();
    }

}

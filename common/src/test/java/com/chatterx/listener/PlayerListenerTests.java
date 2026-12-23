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

package com.chatterx.listener;

import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import com.chatterx.message.ConnectionMessage;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PlayerListenerTests {

    private static final String IN_GLOBAL = "You are now talking in global chat!";
    private static final String IN_LOCAL = "You are now talking in local chat!";

    @TempDir
    Path folder;
    private FakeChatterX plugin;
    private PlayerListener listener;

    @Test
    public void aMessageGoesToTheChannelOfThePlayer() {
        start("");
        final FakeUser alice = join("Alice", "lobby");
        final FakeUser bob = join("Bob", "lobby");
        final FakeUser carol = join("Carol", "survival");
        plugin.editUserCache(cache -> cache.setPlayerChannel(alice.getUuid(), "local"));

        assertTrue(says(alice, "so aqui"));
        assertEquals(List.of("Alice: so aqui"), bob.texts());
        assertEquals(List.of(), carol.texts());
    }

    @Test
    public void aMessageOfAPassthroughChannelIsLeftToTheServer() {
        start("");
        plugin.edit("channels.yml", yaml -> yaml.replaceFirst("(id: global(?s:.*?)broadcast_scope: )GLOBAL", "$1PASSTHROUGH"));
        plugin.start();

        assertFalse(says(join("Alice", "lobby"), "oi"));
    }

    @Test
    public void whoHasNoChannelYetTalksInTheDefaultOne() {
        start("");
        // Online before the plugin started, so nobody told the plugin about this player
        final FakeUser alice = plugin.join("Alice", "lobby");
        final FakeUser bob = join("Bob", "survival");

        assertTrue(says(alice, "oi"));
        assertEquals(List.of("[G] Alice: oi"), bob.texts());
    }

    @Test
    public void whatIsSaidInAChannelThatIsGoneIsNotShownToAnyone() {
        start("");
        final FakeUser alice = join("Alice", "lobby");
        final FakeUser bob = join("Bob", "lobby");
        plugin.editUserCache(cache -> cache.setPlayerChannel(alice.getUuid(), "equipe"));

        assertTrue(says(alice, "a senha do painel e 1234"));
        assertEquals(List.of(), bob.texts());
        assertEquals(List.of("Error: You are trying to talk in an invalid chat channel. Use /channel to switch to a valid one.",
                IN_GLOBAL), alice.texts());

        assertTrue(says(alice, "oi"));
        assertEquals(List.of("[G] Alice: oi"), bob.texts());
    }

    @Test
    public void withoutADefaultChannelTheMessageIsStoppedAndThePlayerIsTold() {
        start("default_channel: nenhum\n");
        final FakeUser alice = plugin.join("Alice", "lobby");
        final FakeUser bob = plugin.join("Bob", "lobby");

        assertTrue(says(alice, "oi"));
        assertEquals(List.of(), bob.texts());
        assertEquals(List.of("Error: You are trying to talk in an invalid chat channel. Use /channel to switch to a valid one."),
                alice.texts());
    }

    @Test
    public void theChannelIsToldOnlyToWhoIsNew() {
        start("");
        final FakeUser alice = plugin.join("Alice", "lobby");
        listener.handlePlayerJoin(alice);
        assertEquals(List.of(IN_GLOBAL), told(alice));

        alice.forget();
        listener.handlePlayerJoin(alice);
        assertEquals(List.of(), told(alice));
    }

    @Test
    public void aServerWithItsOwnChannelTellsItOnce() {
        start("server_default_channels:\n  sur.*: local\n");
        final FakeUser alice = plugin.join("Alice", "survival");
        listener.handlePlayerJoin(alice);
        assertEquals(List.of(IN_LOCAL), told(alice));

        alice.forget();
        alice.server = "survival-2";
        listener.handlePlayerSwitchServer(alice, alice.server);
        assertEquals(List.of(), told(alice));

        alice.server = "lobby";
        listener.handlePlayerSwitchServer(alice, alice.server);
        assertEquals(List.of(), told(alice));
    }

    @Test
    public void aChannelRestrictedInTheNewServerIsLeft() {
        start("");
        plugin.edit("channels.yml", yaml -> yaml.replaceFirst("(id: local(?s:.*?)restricted_servers: )\\[\\s*]", "$1[arena]"));
        plugin.start();
        final FakeUser alice = join("Alice", "lobby");
        plugin.editUserCache(cache -> cache.setPlayerChannel(alice.getUuid(), "LOCAL"));

        alice.server = "arena";
        listener.handlePlayerSwitchServer(alice, alice.server);
        assertEquals(List.of(IN_GLOBAL), told(alice));
        assertEquals(Optional.of("global"), plugin.getUserCache().getPlayerChannel(alice.getUuid()));
    }

    @Test
    public void whoseChannelIsGoneStartsInTheDefaultOne() {
        start("");
        final FakeUser alice = plugin.join("Alice", "lobby");
        plugin.editUserCache(cache -> cache.setPlayerChannel(alice.getUuid(), "equipe"));

        listener.handlePlayerJoin(alice);
        assertEquals(List.of(IN_GLOBAL), told(alice));
    }

    @Test
    public void everybodyIsToldWhoJoinedAndWhoLeft() {
        start("");
        final FakeUser bob = join("Bob", "survival");
        final FakeUser alice = plugin.join("Alice", "lobby");
        listener.handlePlayerJoin(alice);
        listener.handlePlayerQuit(alice);
        plugin.settle();

        assertEquals(List.of("Alice joined the network", "Alice left the network"), bob.texts());
    }

    @Test
    public void aLocalWelcomeStaysInItsServer() {
        start("");
        settings(yaml -> yaml.replaceFirst("(join_and_quit_messages:(?s:.*?)broadcast_scope: )GLOBAL", "$1LOCAL")
                .replace("%name% joined the network", "%name% entered %server%"));
        final FakeUser bob = join("Bob", "survival");
        final FakeUser carol = join("Carol", "lobby");
        listener.handlePlayerJoin(plugin.join("Alice", "lobby"));
        plugin.settle();

        assertEquals(List.of(), bob.texts());
        assertEquals(List.of("Alice entered lobby"), carol.texts());
    }

    @Test
    public void theMessageOfTheServerStaysUnlessChatterXTakesItsPlace() {
        start("");
        final FakeUser alice = plugin.join("Alice", "lobby");
        assertTrue(replacesServerMessage(alice));

        // Switched off with a scope of the plugin: no message at all
        settings(yaml -> yaml.replaceAll("enabled: true(\\R\\s+format: '&e%name%)", "enabled: false$1"));
        assertTrue(replacesServerMessage(alice));

        settings(yaml -> yaml.replaceFirst("(join_and_quit_messages:(?s:.*?)broadcast_scope: )GLOBAL", "$1PASSTHROUGH"));
        assertFalse(replacesServerMessage(alice));
        settings(yaml -> yaml.replaceAll("enabled: false(\\R\\s+format: '&e%name%)", "enabled: true$1"));
        assertFalse(replacesServerMessage(alice));
        settings(yaml -> yaml.replaceFirst("(join_and_quit_messages:(?s:.*?)broadcast_scope: )PASSTHROUGH", "$1GLOBAL_PASSTHROUGH"));
        assertFalse(replacesServerMessage(alice));
    }

    @Test
    public void whoJoinsInSilenceIsNotAnnouncedByTheServerEither() {
        start("");
        settings(yaml -> yaml.replaceFirst("(join_and_quit_messages:(?s:.*?)broadcast_scope: )GLOBAL", "$1PASSTHROUGH"));
        final FakeUser alice = plugin.join("Alice", "lobby").allow("chatterx.silent_join");

        assertTrue(replacesServerMessage(alice));
        assertFalse(new ConnectionMessage(alice, ConnectionMessage.Type.QUIT, plugin).replacesServerMessage());
    }

    private void start(@NotNull String channels) {
        plugin = new FakeChatterX(folder).write("filters.yml", "filters: {}\nreplacers: {}\n");
        if (!channels.isEmpty()) {
            plugin.write("channels.yml", channels);
        }
        plugin.start();
        listener = new PlayerListener(plugin) {
        };
    }

    private void settings(@NotNull UnaryOperator<String> change) {
        plugin.edit("config.yml", change).start();
    }

    /**
     * Joins and forgets what was received until then
     */
    @NotNull
    private FakeUser join(@NotNull String name, @NotNull String server) {
        final FakeUser user = plugin.join(name, server);
        listener.handlePlayerJoin(user);
        plugin.settle();
        plugin.getOnlinePlayers().forEach(online -> ((FakeUser) online).forget());
        return user;
    }

    private boolean says(@NotNull FakeUser player, @NotNull String text) {
        final boolean stopped = listener.handlePlayerChat(player, text);
        plugin.settle();
        return stopped;
    }

    /**
     * @return what the plugin told this player, without the welcome messages
     */
    @NotNull
    private List<String> told(@NotNull FakeUser player) {
        plugin.settle();
        return player.texts().stream().filter(text -> !text.contains(" the network")).toList();
    }

    private boolean replacesServerMessage(@NotNull FakeUser player) {
        return new ConnectionMessage(player, ConnectionMessage.Type.JOIN, plugin).replacesServerMessage();
    }

}

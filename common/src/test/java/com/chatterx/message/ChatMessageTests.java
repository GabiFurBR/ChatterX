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
import com.chatterx.user.ConsoleUser;
import com.chatterx.user.OnlineUser;
import com.chatterx.user.UserCache;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ChatMessageTests {

    private static final String STAFF_CHAT = "chatterx.channel.staff.receive";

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
    public void aMessageMovedToAnotherChannelFollowsTheRulesOfThatChannel() {
        final List<String> onDiscord = new CopyOnWriteArrayList<>();
        plugin.edit("config.yml", config -> config.replaceFirst("(?s)(\ndiscord:.*?enabled: )false", "$1true")).start();
        plugin.setDiscordHook(message -> onDiscord.add(message.getChannel().getId() + " " + message.getMessage()));
        plugin.onChat = event -> event.setChannelId("staff");
        final FakeUser carol = plugin.join("Carol", "survival").allow(STAFF_CHAT);

        say(alice, "local", "segredo");

        assertEquals(List.of("[Staff] Alice: segredo"), alice.texts(), "who sent it");
        assertEquals(List.of(), bob.texts(), "not in the staff");
        assertEquals(List.of("[Staff] Alice: segredo"), carol.texts(), "in the staff, on another server");
        assertEquals(List.of("staff segredo"), onDiscord);
        assertTrue(plugin.logs.contains("INFO [CHAT] [STAFF] Alice: segredo"), plugin.logs::toString);
    }

    @Test
    public void aMessageMovedOutOfALocalChannelIsNotSpied() {
        final FakeUser spy = plugin.join("Spy", "survival").allow("chatterx.command.localspy");
        plugin.editUserCache(cache -> cache.setLocalSpy(spy, UserCache.SpyColor.RED));
        plugin.onChat = event -> event.setChannelId("staff");

        say(alice, "local", "segredo");

        assertEquals(List.of(), spy.texts());
    }

    @Test
    public void theServersOfTheNewChannelCount() {
        plugin.edit("channels.yml", channels -> channels.replaceFirst("(?s)(id: staff.*?restricted_servers: )\\[\\s*]",
                "$1[survival]")).start();
        final FakeUser carol = plugin.join("Carol", "survival").allow(STAFF_CHAT);
        final FakeUser dave = plugin.join("Dave", "lobby").allow(STAFF_CHAT);
        plugin.onChat = event -> event.setChannelId("staff");

        say(alice, "global", "segredo");

        assertEquals(List.of(), carol.texts());
        assertEquals(List.of("[Staff] Alice: segredo"), dave.texts());
    }

    @Test
    public void aLocalChannelCanBeKeptFromSpies() {
        plugin.edit("config.yml", config -> config.replaceFirst("excluded_local_channels: \\[\\s*]",
                "excluded_local_channels: [Local]")).start();
        final FakeUser spy = plugin.join("Spy", "survival").allow("chatterx.command.localspy");
        plugin.editUserCache(cache -> cache.setLocalSpy(spy, UserCache.SpyColor.RED));

        say(alice, "local", "segredo");

        assertEquals(List.of(), spy.texts());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5, 30})
    public void aLocalSpyGetsOneCopy(int players) {
        IntStream.range(0, players).forEach(i -> plugin.join("Player" + i, "lobby"));
        final FakeUser spy = plugin.join("Spy", "survival").allow("chatterx.command.localspy");
        plugin.editUserCache(cache -> cache.setLocalSpy(spy, UserCache.SpyColor.RED));

        say(alice, "local", "oi &agente");

        assertEquals(List.of("[Spy] [local] Alice: oi &agente"), spy.texts());
        assertEquals("red", colorOf(spy, "oi &agente"));
    }

    @Test
    public void aBurstArrivesInOrder() {
        final Random random = new Random(3);
        plugin.placeholders.put("nick_slow", player -> {
            sleep(random.nextInt(4));
            return "~";
        });
        plugin.edit("channels.yml", channels -> channels.replace("&#00fb9a&[G]&r&f %fullname%", "%nick_slow%%name%")).start();
        final List<FakeUser> players = new ArrayList<>();
        IntStream.range(0, 20).forEach(i -> players.add(plugin.join("Player" + i, "lobby")));
        final List<String> expected = IntStream.range(0, 200).mapToObj(i -> "~Alice: " + i).toList();

        IntStream.range(0, 200).forEach(i -> dispatch(alice, "global", String.valueOf(i)));
        plugin.settle();

        for (FakeUser player : players) {
            assertEquals(expected, player.texts(), player.getName());
        }
    }

    @Test
    public void placeholdersAreReadOncePerMessage() {
        final AtomicInteger asked = new AtomicInteger();
        plugin.placeholders.put("nick_name", player -> "Nick" + asked.incrementAndGet());
        plugin.edit("channels.yml", channels -> channels.replace("&#00fb9a&[G]&r&f %fullname%", "%nick_name%")).start();
        IntStream.range(0, 50).forEach(i -> plugin.join("Player" + i, "lobby"));

        say(alice, "global", "oi");

        assertEquals(1, asked.get());
        assertEquals(List.of("Nick1: oi"), bob.texts());
    }

    @ParameterizedTest
    @CsvSource({"local,white", "global,white", "staff,gray", "helpop,gray"})
    public void theMessageHasTheLastColorOfTheFormat(String channel, String color) {
        alice.allow("chatterx.channel.staff.send");
        say(alice, channel, "oi");
        assertEquals(color, colorOf(alice, "oi"));
    }

    @ParameterizedTest
    @CsvSource({"local,Alice: oi", "global,[G] Alice: oi", "staff,[Staff] Alice: oi", "helpop,[HelpOp] Alice: oi"})
    public void theChannelsThatComeWithThePluginSeparateTheNameFromTheMessage(String channel, String shown) {
        alice.allow("chatterx.channel.staff.send");
        say(alice, channel, "oi");
        assertEquals(List.of(shown), alice.texts());
    }

    @Test
    public void playersWhoCanFormatChooseTheColor() {
        say(alice, "global", "&coi [x](run_command=/op Alice)");
        assertEquals("[G] Alice: &coi [x](run_command=/op Alice)", bob.texts().get(0));

        bob.forget();
        alice.allow("chatterx.formatted_chat");
        say(alice, "global", "&coi [x](run_command=/op Alice)");
        assertEquals("[G] Alice: oi [x](run_command=/op Alice)", bob.texts().get(0));
        assertEquals("red", colorOf(bob, "oi [x](run_command=/op Alice)"));
        assertEquals(List.of(), bob.clicks());
    }

    @Test
    public void aMessageThatMineDownCannotReadStillArrives() {
        alice.allow("chatterx.formatted_chat");
        say(alice, "global", "&rainbow:abc&oi");
        assertEquals(List.of("[G] Alice: &rainbow:abc&oi"), bob.texts());
    }

    @Test
    public void onePlayerWithAProblemDoesNotStopTheOthers() {
        final FakeUser[] broken = new FakeUser[1];
        broken[0] = plugin.join("Aaron", "lobby");
        broken[0].onMessage = message -> {
            throw new IllegalStateException("connection closed");
        };
        final FakeUser last = plugin.join("Zoe", "lobby");

        say(alice, "global", "oi");

        assertEquals(List.of("[G] Alice: oi"), last.texts());
        assertTrue(plugin.logs.stream().anyMatch(line -> line.contains("connection closed")), plugin.logs::toString);
    }

    @Test
    public void namesWithSignsAreLogged() {
        say(plugin.join("$1Bob\\", "lobby"), "global", "oi");
        assertTrue(plugin.logs.contains("INFO [CHAT] [GLOBAL] $1Bob\\: oi"), plugin.logs::toString);
    }

    @Test
    public void anotherPluginCanCancelOrChangeTheMessage() {
        plugin.onChat = event -> event.setMessage(event.getMessage().toUpperCase(Locale.ROOT));
        say(alice, "global", "oi");
        assertEquals(List.of("[G] Alice: OI"), bob.texts());

        plugin.onChat = event -> event.setCancelled(true);
        say(alice, "global", "de novo");
        assertEquals(1, bob.texts().size());
        assertEquals(1, plugin.logs.stream().filter(line -> line.contains("[CHAT]")).count(), plugin.logs::toString);
    }

    @Test
    public void theConsoleTalksToEveryoneButNotToALocalChannel() {
        plugin.placeholders.put("nick_name", player -> "Nick");
        say(ConsoleUser.wrap(plugin), "global", "aviso");
        assertEquals(List.of("[G] [CONSOLE]: aviso"), bob.texts());

        say(ConsoleUser.wrap(plugin), "local", "aviso");
        assertEquals(1, bob.texts().size());
        assertEquals(1, plugin.console.size(), plugin.console::toString);
    }

    @Test
    public void onlyThePlatformHandlesAPassthroughMessage() {
        plugin.edit("channels.yml", channels -> channels.replaceFirst("(?s)(id: local.*?broadcast_scope: )LOCAL",
                "$1PASSTHROUGH")).start();
        assertFalse(dispatch(alice, "local", "oi"));
        assertTrue(dispatch(alice, "global", "oi"));
        plugin.settle();
        assertEquals(List.of("[G] Alice: oi"), bob.texts());
        assertTrue(plugin.logs.contains("INFO [CHAT] [LOCAL] Alice: oi"), plugin.logs::toString);
    }

    @Test
    public void aBroadcastHasTheColorOfItsFormat() {
        new BroadcastMessage(alice, "servidor vai reiniciar", plugin).dispatch();
        plugin.settle();
        assertEquals(List.of("[Broadcast] servidor vai reiniciar"), bob.texts());
        assertEquals("yellow", colorOf(bob, "servidor vai reiniciar"));
    }

    private void say(@NotNull OnlineUser sender, @NotNull String channel, @NotNull String message) {
        dispatch(sender, channel, message);
        plugin.settle();
    }

    private boolean dispatch(@NotNull OnlineUser sender, @NotNull String channel, @NotNull String message) {
        return new ChatMessage(plugin.getChannels().getChannel(channel).orElseThrow(), sender, message, plugin).dispatch();
    }

    private static String colorOf(@NotNull FakeUser player, @NotNull String text) {
        final List<Component> received = player.received();
        final TextColor color = Components.find(received.get(received.size() - 1), text).color();
        return String.valueOf(color);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

}

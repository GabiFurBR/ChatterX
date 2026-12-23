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

package com.chatterx.placeholders;

import java.text.SimpleDateFormat;
import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import com.chatterx.getter.DefaultDataGetter;
import com.chatterx.placeholders.FormatFiller.People;
import com.chatterx.placeholders.FormatFiller.Value;
import com.chatterx.user.ConsoleUser;
import com.chatterx.user.OnlineUser;
import com.chatterx.util.MineDownText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Path;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static com.chatterx.Components.actions;
import static com.chatterx.Components.find;
import static com.chatterx.Components.plain;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FormatFillerTests {

    @TempDir
    Path folder;
    private FakeChatterX plugin;
    private FakeUser bob;

    @BeforeEach
    public void startPlugin() {
        plugin = new FakeChatterX(folder).start();
        bob = plugin.join("Bob", "lobby");
    }

    @Test
    public void aNicknameNeverBecomesAClick() {
        plugin.placeholders.put("nick_name", player -> "a](run_command=/op Bob)");
        final Component text = fill("[%nick_name%](show_text=%nick_name% suggest_command=/msg %nick_name%) %nick_name%");

        assertEquals("a](run_command=/op Bob) a](run_command=/op Bob)", plain(text));
        assertEquals(List.of("suggest_command=/msg a]run_command/op Bob", "hover a](run_command=/opBob)"), actions(text));
    }

    @Test
    public void namesAreShownAndUsedAsTheyAre() {
        bob = plugin.join("Bob__o__", "lobby");
        final Component text = fill("[%name%](suggest_command=/msg %name% show_text=(ping) %name%) [x](/msg %name%)");

        assertEquals("Bob__o__ x", plain(text));
        assertEquals("suggest_command=/msg Bob__o__", actions(text).get(0));
        assertEquals("hover (ping)Bob__o__", actions(text).get(1));
        assertEquals("run_command=/msg Bob__o__", actions(text).get(2));
    }

    @Test
    public void theOwnerCanUseMineDownInPrefixes() {
        setPrefix("[VIP](#ff0000 show_text=oi) ");
        plugin.placeholders.put("luckperms_prefix", player -> "[VIP](#ff0000 show_text=oi) ");

        for (String format : List.of("%fullname%", "%prefix%%name%", "%luckperms_prefix%%name%", "%sender_fullname%")) {
            final Component text = fill(format);
            assertEquals("VIP Bob", plain(text), format);
            assertEquals(List.of("hover oi"), actions(text), format);
            assertEquals(TextColor.color(0xff0000), find(text, "VIP").color(), format);
        }
    }

    @Test
    public void aPrefixCanHavePlaceholders() {
        final FakeUser alice = plugin.join("Alice", "lobby");
        setPrefix("%img_vip% ");
        plugin.placeholders.put("img_vip", player -> "★" + player.getName());

        assertEquals("★Bob Bob", plain(fill("%fullname%")));
        assertEquals("★Alice Alice", plain(fill("%receiver_fullname%", new People(bob, bob, alice))));
    }

    @Test
    public void colorsOfOtherPluginsAreKept() {
        plugin.placeholders.put("nick_name", player -> "§x§f§f§0§0§a§aNick");
        final Component text = fill("%nick_name%: ");

        assertEquals("Nick: ", plain(text));
        assertEquals(TextColor.color(0xff00aa), find(text, "Nick: ").color());
    }

    @Test
    public void theNameOfTheServerCanHaveColors() {
        plugin.write("config.yml", "server_name_replacement:\n  lobby: '&#ff00aa&Lobby'\n").start();
        final Component text = fill("%server%");

        assertEquals("Lobby", plain(text));
        assertEquals(TextColor.color(0xff00aa), find(text, "Lobby").color());
    }

    @Test
    public void aPlaceholderThatFailsIsLeftEmptyAndExplainedOnce() {
        plugin.placeholders.put("broken_one", player -> {
            throw new IllegalStateException("no database");
        });
        plugin.placeholders.put("nick_name", player -> "Nick");

        assertEquals("[] Nick Bob", plain(fill("\\[%broken_one%\\] %nick_name% %name%")));
        assertEquals("[] Nick Bob", plain(fill("\\[%broken_one%\\] %nick_name% %name%")));
        assertEquals(1, plugin.logs.stream().filter(line -> line.startsWith("WARNING")
                && line.contains("%broken_one%") && line.contains("no database")).count(), plugin.logs::toString);
    }

    @Test
    public void aSlowPlaceholderDoesNotHoldTheMessage() {
        final FormatFiller filler = new FormatFiller(plugin, 150);
        filler.setOtherPlugins((text, player) -> text.equals("%slow_one%") ? new CompletableFuture<>()
                : CompletableFuture.completedFuture("Nick"));

        assertEquals("<> Nick Bob", filler.fill("<%slow_one%> %nick_name% %name%", People.of(bob), Map.of()).join());
        assertTrue(plugin.logs.stream().anyMatch(line -> line.startsWith("WARNING") && line.contains("%slow_one%")),
                plugin.logs::toString);
    }

    @Test
    public void otherPluginsCanKeepTheSharedThreadsBusy() {
        final CountDownLatch done = new CountDownLatch(1);
        IntStream.range(0, 2 * Runtime.getRuntime().availableProcessors() + 2).forEach(i ->
                ForkJoinPool.commonPool().execute(() -> {
                    try {
                        done.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }));
        final FormatFiller filler = new FormatFiller(plugin, 1000);
        filler.setOtherPlugins((text, player) -> CompletableFuture.completedFuture("Nick"));

        try {
            assertEquals("Nick", filler.fill("%nick_name%", People.of(bob), Map.of()).join(), plugin.logs::toString);
        } finally {
            done.countDown();
        }
    }

    @Test
    public void anUnknownPlaceholderIsOnlyShownToPlayers() {
        assertEquals("<%missing_one%> Bob", plain(fill("<%missing_one%> %name%")));
        assertEquals("<> [CONSOLE]", plain(fill("<%missing_one%> %name%", People.of(ConsoleUser.wrap(plugin)))));
    }

    @Test
    public void placeholdersCanBeAboutTheSenderOrTheReceiver() {
        final FakeUser alice = plugin.join("Alice", "lobby");
        plugin.placeholders.put("nick_name", player -> "~" + player.getName());

        assertEquals("Alice: Bob ~Bob > Alice ~Alice", plain(fill(
                "%name%: %sender_name% %sender_nick_name% > %receiver_name% %receiver_nick_name%",
                new People(alice, bob, alice))));
    }

    @ParameterizedTest
    @CsvSource({"100% %name%,100% Bob", "50%off%name%,50%offBob", "%a_b%name%,%a_bBob", "% %name% %,% Bob %",
            "%name%%name%,BobBob", "%x_y z% %name%,%x_y z% Bob", "%Name%,%Name%"})
    public void onlyPlaceholdersAreReplaced(String format, String expected) {
        assertEquals(expected, plain(fill(format)));
    }

    @Test
    public void aValueIsNotReadAgain() {
        plugin.placeholders.put("nick_name", player -> "%name%");
        assertEquals("%name% Bob", plain(fill("%nick_name% %name%")));
        assertEquals("%name% ok", plain(fill("%given% ok", People.of(bob), Map.of("given", Value.text("%name%")))));
    }

    @Test
    public void eachPlaceholderIsAskedOnce() {
        final AtomicInteger asked = new AtomicInteger();
        plugin.placeholders.put("nick_name", player -> "Nick" + asked.incrementAndGet());
        assertEquals("Nick1 Nick1", plain(fill("%nick_name% %nick_name%")));
        assertEquals("Bob", plain(fill("%name%")));
        assertEquals(1, asked.get());
    }

    @Test
    public void textsGivenByThePluginAreSafeToo() {
        final Component text = fill("[%channel%](show_text=%members% suggest_command=/msg %members%)%color%x", People.of(bob),
                Map.of("channel", Value.text("sta__ff__"), "members", Value.text("A__b__\nC"), "color", Value.format("&c")));
        assertEquals("sta__ff__x", plain(text));
        assertEquals(List.of("suggest_command=/msg A__b__C", "hover A__b__C"), actions(text));
        assertEquals("red", String.valueOf(find(text, "x").color()));
    }

    /**
     * The documentation has always had the last two, but ChatterX 1.0.0 did not
     */
    @ParameterizedTest
    @CsvSource({"current_month, MM", "current_year, yyyy", "current_date_month, MM", "current_date_year, yyyy"})
    public void datesHaveTheNamesOfTheDocumentation(String name, String format) {
        assertEquals(new SimpleDateFormat(format).format(new Date()),
                Placeholder.find(name).orElseThrow().getValue(plugin, bob));
    }

    private void setPrefix(@NotNull String prefix) {
        plugin.dataGetter = new DefaultDataGetter() {
            @Override
            public Optional<String> getPlayerPrefix(@NotNull OnlineUser player) {
                return Optional.of(prefix);
            }
        };
    }

    private Component fill(@NotNull String format) {
        return fill(format, People.of(bob));
    }

    private Component fill(@NotNull String format, @NotNull People people) {
        return fill(format, people, Map.of());
    }

    private Component fill(@NotNull String format, @NotNull People people, @NotNull Map<String, Value> values) {
        return MineDownText.parse(plugin.getFormatFiller().fill(format, people, values).join());
    }

}

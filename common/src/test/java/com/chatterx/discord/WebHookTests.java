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

package com.chatterx.discord;

import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import com.chatterx.message.ChatMessage;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class WebHookTests {

    private static final String SECRET = "a-secret-token";

    @TempDir
    Path folder;
    private HttpServer discord;
    private FakeChatterX plugin;
    /**
     * The messages that got to Discord, such as {@code /global {"content": ...}}
     */
    private final List<String> requests = new CopyOnWriteArrayList<>();
    /**
     * What Discord answers next. After these, it accepts everything.
     */
    private final Queue<Integer> answers = new ConcurrentLinkedQueue<>();
    private final CountDownLatch open = new CountDownLatch(1);

    @BeforeEach
    public void startDiscord() throws IOException {
        discord = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        discord.setExecutor(Executors.newCachedThreadPool(task -> {
            final Thread thread = new Thread(task);
            thread.setDaemon(true);
            return thread;
        }));
        discord.createContext("/", exchange -> {
            final String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requests.add(exchange.getRequestURI().getPath() + " " + body);
            if (exchange.getRequestURI().getPath().equals("/slow")) {
                try {
                    open.await(20, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    throw new IOException(e);
                }
            }
            final Integer answer = answers.poll();
            final int status = answer == null ? 204 : answer;
            if (status == 429) {
                exchange.getResponseHeaders().add("Retry-After", "1");
            }
            final byte[] reason = "{\"message\": \"the reason\", \"retry_after\": 0.05}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, status == 204 ? -1 : reason.length);
            if (status != 204) {
                exchange.getResponseBody().write(reason);
            }
            exchange.close();
        });
        discord.start();
    }

    @AfterEach
    public void stopDiscord() {
        open.countDown();
        discord.stop(0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"INLINE", "EMBEDDED"})
    public void everyTextIsValidJson(String style) {
        start(style, Map.of("global", "/global"));
        final String text = "he said \"hi\" \\ {CHAT_MESSAGE}\n\tção \u0001 🦜";
        say("Al\"ice\\", "global", text);
        waitFor(() -> requests.size() == 1);

        final JsonObject json = new JsonParser().parse(requests.get(0).substring("/global ".length())).getAsJsonObject();
        if (style.equals("INLINE")) {
            assertEquals(text, json.get("content").getAsString());
            assertEquals("[global] Al\"ice\\", json.get("username").getAsString());
        } else {
            final JsonObject embed = json.getAsJsonArray("embeds").get(0).getAsJsonObject();
            assertEquals(text, embed.get("description").getAsString());
            assertEquals("Al\"ice\\ • global", embed.getAsJsonObject("footer").get("text").getAsString());
            final Duration age = Duration.between(Instant.parse(embed.get("timestamp").getAsString()), Instant.now());
            assertTrue(!age.isNegative() && age.toMinutes() < 1, age::toString);
        }
        assertEquals(0, json.getAsJsonObject("allowed_mentions").getAsJsonArray("parse").size());
    }

    @ParameterizedTest
    @CsvSource({"DiscordFan, D*scordFan", "xXclydeXx, xXcly*eXx", "Alice, Alice"})
    public void namesThatDiscordRefusesAreChanged(String name, String shown) {
        start("INLINE", Map.of("global", "/global"));
        say(name, "global", "discord");
        waitFor(() -> requests.size() == 1);
        assertTrue(requests.get(0).contains("\"username\": \"[global] " + shown + "\""), requests::toString);
        assertTrue(requests.get(0).contains("\"content\": \"discord\""), requests::toString);
    }

    @Test
    public void aBadAddressIsExplainedWithoutShowingIt() {
        start("INLINE", Map.of("global", "/global", "staff", "htps//discord.com/api/" + SECRET + " x", "helpop", ""));
        say("Alice", "staff", "um");
        say("Alice", "helpop", "dois");
        say("Alice", "GLOBAL", "tres");
        waitFor(() -> requests.size() == 1);

        assertEquals(List.of("/global tres"), contents());
        assertEquals(2, warnings().size(), warnings()::toString);
        assertTrue(warnings().stream().anyMatch(line -> line.contains("\"staff\"")), warnings()::toString);
        assertFalse(String.join("", plugin.logs).contains(SECRET), plugin.logs::toString);
    }

    @Test
    public void messagesArriveInOrder() {
        start("INLINE", Map.of("global", "/global", "staff", "/staff"));
        IntStream.range(0, 40).forEach(i -> say("Alice", i % 2 == 0 ? "global" : "staff", "m" + i));
        waitFor(() -> requests.size() == 40);
        assertEquals(IntStream.range(0, 20).mapToObj(i -> "/global m" + i * 2).toList(),
                contents().stream().filter(text -> text.startsWith("/global")).toList());
        assertEquals(IntStream.range(0, 20).mapToObj(i -> "/staff m" + (i * 2 + 1)).toList(),
                contents().stream().filter(text -> text.startsWith("/staff")).toList());
    }

    @Test
    public void whenDiscordAsksToWaitTheMessageIsSentAgain() {
        answers.addAll(List.of(204, 429, 429));
        start("INLINE", Map.of("global", "/global"));
        final long start = System.nanoTime();
        say("Alice", "global", "um");
        say("Alice", "global", "dois");
        say("Alice", "global", "tres");
        waitFor(() -> requests.size() == 5);
        assertEquals(List.of("/global um", "/global dois", "/global dois", "/global dois", "/global tres"), contents());
        assertTrue(System.nanoTime() - start >= TimeUnit.SECONDS.toNanos(2), "It did not wait");
        assertEquals(List.of(), warnings());
    }

    @Test
    public void aProblemOfDiscordIsTriedAgain() {
        answers.addAll(List.of(500, 502, 204, 500, 500, 500, 204));
        start("INLINE", Map.of("global", "/global"));
        say("Alice", "global", "um");
        say("Alice", "global", "dois");
        say("Alice", "global", "tres");
        waitFor(() -> requests.size() == 7);
        assertEquals(List.of("/global um", "/global um", "/global um", "/global dois", "/global dois", "/global dois",
                "/global tres"), contents());
        assertEquals(1, warnings().size(), warnings()::toString);
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 403, 404})
    public void aDeletedWebhookIsNotUsedAgain(int answer) {
        answers.add(answer);
        start("INLINE", Map.of("global", "/" + SECRET, "staff", "/staff"));
        say("Alice", "global", "um");
        waitFor(() -> !warnings().isEmpty());
        say("Alice", "global", "dois");
        say("Alice", "staff", "tres");
        waitFor(() -> requests.size() == 2);
        assertEquals(List.of("/" + SECRET + " um", "/staff tres"), contents());
        assertEquals(1, warnings().size(), warnings()::toString);
        assertTrue(warnings().get(0).contains("\"global\"") && warnings().get(0).contains("" + answer), warnings()::toString);
        assertFalse(String.join("", plugin.logs).contains(SECRET), plugin.logs::toString);
    }

    @Test
    public void aMessageThatDiscordRefusesDoesNotStopTheNext() {
        answers.addAll(List.of(400, 400));
        start("INLINE", Map.of("global", "/global"));
        say("Alice", "global", "um");
        say("Alice", "global", "dois");
        say("Alice", "global", "tres");
        waitFor(() -> requests.size() == 3);
        assertEquals(List.of("/global um", "/global dois", "/global tres"), contents());
        assertEquals(1, warnings().size(), warnings()::toString);
        assertTrue(warnings().get(0).contains("the reason"), warnings()::toString);
    }

    @Test
    public void withoutInternetTheChatGoesOn() {
        discord.stop(0);
        start("INLINE", Map.of("global", "/" + SECRET));
        final FakeUser bob = plugin.join("Bob", "lobby");
        say("Alice", "global", "um");
        say("Alice", "global", "dois");
        plugin.settle();
        assertEquals(2, bob.texts().size());
        waitFor(() -> !warnings().isEmpty());
        assertTrue(warnings().get(0).contains("\"global\""), warnings()::toString);
        assertFalse(String.join("", plugin.logs).contains(SECRET), plugin.logs::toString);
    }

    @Test
    public void whenThereAreTooManyMessagesTheLastOnesArrive() {
        start("INLINE", Map.of("global", "/slow"));
        IntStream.range(0, 250).forEach(i -> say("Alice", "global", "m" + i));
        plugin.settle();
        open.countDown();
        waitFor(() -> contents().contains("/slow m249"));
        assertEquals(101, requests.size());
        assertEquals("/slow m0", contents().get(0));
        assertEquals("/slow m150", contents().get(1));
        assertEquals(1, warnings().size(), warnings()::toString);
    }

    @Test
    public void aReloadTurnsItOnAndOff() {
        plugin = new FakeChatterX(folder).start();
        assertTrue(plugin.getDiscordHook().isEmpty());

        plugin.edit("config.yml", config -> config.replaceFirst("(discord:\\s(?s:.*?)enabled: )false", "$1true")
                .replace("channel_webhooks: {}", "channel_webhooks:\n    global: " + address("/global")));
        plugin.reload();
        final DiscordHook first = plugin.getDiscordHook().orElseThrow();
        assertInstanceOf(WebHook.class, first);
        say("Alice", "global", "um");
        waitFor(() -> requests.size() == 1);

        plugin.edit("config.yml", config -> config.replace(address("/global"), address("/other")));
        plugin.reload();
        assertNotSame(first, plugin.getDiscordHook().orElseThrow());
        say("Alice", "global", "dois");
        waitFor(() -> requests.size() == 2);
        assertEquals(List.of("/global um", "/other dois"), contents());

        plugin.edit("config.yml", config -> config.replaceFirst("(discord:\\s(?s:.*?)enabled: )true", "$1false"));
        plugin.reload();
        assertTrue(plugin.getDiscordHook().isEmpty());
    }

    private void start(@NotNull String style, @NotNull Map<String, String> webhooks) {
        final StringBuilder config = new StringBuilder("discord:\n  enabled: true\n  format_style: " + style
                + "\n  channel_webhooks:\n");
        webhooks.forEach((channel, path) -> config.append("    ").append(channel).append(": '")
                .append(path.startsWith("/") ? address(path) : path).append("'\n"));
        plugin = new FakeChatterX(folder).write("config.yml", config.toString()).start();
        plugin.setDiscordHook(new WebHook(plugin, 10));
    }

    @NotNull
    private String address(@NotNull String path) {
        return "http://127.0.0.1:" + discord.getAddress().getPort() + path;
    }

    private void say(@NotNull String name, @NotNull String channel, @NotNull String text) {
        final FakeUser player = plugin.join(name, "lobby").allow("chatterx.bypass_filters", "chatterx.channel.staff.send",
                "chatterx.channel.helpop.send");
        new ChatMessage(plugin.getChannels().getChannel(channel).orElseThrow(), player, text, plugin).dispatch();
    }

    /**
     * @return where each message went and its text, such as {@code /global hello}
     */
    @NotNull
    private List<String> contents() {
        return requests.stream().map(request -> request.split(" ", 2)).map(request -> request[0] + " "
                + new JsonParser().parse(request[1]).getAsJsonObject().get("content").getAsString()).toList();
    }

    @NotNull
    private List<String> warnings() {
        return plugin.logs.stream().filter(line -> !line.startsWith("INFO")).toList();
    }

    private static void waitFor(@NotNull BooleanSupplier condition) {
        final long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (!condition.getAsBoolean() && System.nanoTime() < end) {
            try {
                Thread.sleep(5);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
        assertTrue(condition.getAsBoolean(), "It took too long");
    }

}

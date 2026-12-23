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

package com.chatterx.user;

import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import com.chatterx.message.PrivateMessage;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class UserCacheStoreTests {

    private static final String FILE = "user_cache.yml";
    private static final UUID ALICE = UUID.nameUUIDFromBytes("Alice".getBytes());
    private static final UUID BOB = UUID.nameUUIDFromBytes("Bob".getBytes());
    private static final long NEVER = 3_600_000;

    @TempDir
    Path folder;
    private FakeChatterX plugin;

    @BeforeEach
    public void createPlugin() {
        plugin = new FakeChatterX(folder);
    }

    @Test
    public void privateMessagesSaveNothing() {
        start(1);
        final FakeUser alice = plugin.join("Alice", "lobby");
        alice.operator = true;
        plugin.join("Bob", "lobby");

        new PrivateMessage(alice, List.of("Bob"), "oi", plugin).dispatch();
        plugin.settle();
        plugin.shutdown();

        assertFalse(Files.exists(file()));
    }

    @Test
    public void changesAreSavedAWhileLater() {
        start(300);
        plugin.editUserCache(cache -> cache.setPlayerChannel(ALICE, "global"));
        plugin.editUserCache(cache -> cache.setPlayerChannel(BOB, "local"));
        assertFalse(Files.exists(file()), "The chat waited for the disk");

        waitForFile();
        assertEquals(Optional.of("global"), saved().getPlayerChannel(ALICE));
        assertEquals(Optional.of("local"), saved().getPlayerChannel(BOB));
    }

    @Test
    public void whatIsLeftIsSavedWhenTheServerStops() {
        start(NEVER);
        plugin.editUserCache(cache -> cache.setPlayerChannel(ALICE, "staff"));
        assertFalse(Files.exists(file()), "The chat waited for the disk");

        plugin.shutdown();
        assertEquals(Optional.of("staff"), saved().getPlayerChannel(ALICE));

        // Such as a player who leaves while the server stops
        plugin.editUserCache(cache -> cache.setPlayerChannel(BOB, "local"));
        assertEquals(Optional.of("local"), saved().getPlayerChannel(BOB));
    }

    @Test
    public void aFileOfTheFirstVersionStaysTheSame() {
        final String file = """
                playerChannels:
                  %s: staff
                  %s: global
                localSpies:
                  %s: DARK_GRAY
                socialSpies:
                  %s: RED
                """.formatted(ALICE, BOB, ALICE, BOB);
        plugin.write(FILE, file);
        start(NEVER);

        assertEquals(Optional.of("staff"), plugin.getUserCache().getPlayerChannel(ALICE));
        assertTrue(plugin.getUserCache().isLocalSpying(plugin.join("Alice", "lobby")));
        assertTrue(plugin.getUserCache().isSocialSpying(plugin.join("Bob", "lobby")));

        plugin.editUserCache(cache -> cache.setPlayerChannel(BOB, "global"));
        plugin.shutdown();
        assertEquals(file.lines().sorted().toList(), plugin.read(FILE).lines().sorted().toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "playerChannels:\n  0f3a3f0c-7d54", "playerChannels: {", "- a\n- b\n", "\u0000\u0000\u0000",
            "playerChannels: 7\n"})
    public void aBrokenFileIsSetAside(String broken) throws IOException {
        plugin.write(FILE, broken);
        start(NEVER);

        assertEquals(Optional.empty(), plugin.getUserCache().getPlayerChannel(ALICE));
        assertEquals(List.of(broken), setAside());
        assertTrue(plugin.logs.stream().anyMatch(line -> line.startsWith("WARNING") && line.contains("user_cache_broken")),
                plugin.logs::toString);

        plugin.editUserCache(cache -> cache.setPlayerChannel(ALICE, "local"));
        plugin.shutdown();
        assertEquals(Optional.of("local"), saved().getPlayerChannel(ALICE));
    }

    @Test
    public void oneBrokenLineDoesNotTakeTheOthersAway() throws IOException {
        final String file = "playerChannels:\n  " + ALICE + ": staff\n  Bob: global\nsocialSpies:\n  " + ALICE + ": PINK\n  "
                + BOB + ": RED\n";
        plugin.write(FILE, file);
        start(NEVER);

        assertEquals(Optional.of("staff"), plugin.getUserCache().getPlayerChannel(ALICE));
        assertTrue(plugin.getUserCache().isSocialSpying(plugin.join("Bob", "lobby")));
        assertFalse(plugin.getUserCache().isSocialSpying(plugin.join("Alice", "lobby")));
        assertEquals(List.of(file), setAside());

        plugin.shutdown();
        assertEquals(Optional.of("staff"), saved().getPlayerChannel(ALICE));
    }

    @Test
    public void nothingIsLostWhenManyChangeAtOnce() {
        start(1);
        final List<UUID> players = IntStream.range(0, 4000).mapToObj(i -> new UUID(7, i)).toList();
        final List<CompletableFuture<Void>> threads = new ArrayList<>();
        IntStream.range(0, 8).forEach(thread -> {
            final CompletableFuture<Void> done = new CompletableFuture<>();
            threads.add(done);
            new Thread(() -> {
                try {
                    for (int i = thread; i < players.size(); i += 8) {
                        final UUID player = players.get(i);
                        plugin.editUserCache(cache -> cache.setPlayerChannel(player, "local"));
                    }
                    done.complete(null);
                } catch (Throwable e) {
                    done.completeExceptionally(e);
                }
            }).start();
        });
        threads.forEach(CompletableFuture::join);
        plugin.shutdown();

        final UserCache saved = saved();
        assertEquals(List.of(), players.stream().filter(player -> saved.getPlayerChannel(player).isEmpty()).toList());
        assertEquals(List.of(), plugin.logs.stream().filter(line -> !line.startsWith("INFO")).toList());
    }

    @Test
    public void aSaveThatFailsIsTriedAgain() throws IOException {
        start(1);
        Files.createDirectories(file().resolve("in the way"));
        plugin.editUserCache(cache -> cache.setPlayerChannel(ALICE, "staff"));
        waitFor(() -> plugin.logs.stream().anyMatch(line -> line.startsWith("WARNING") && line.contains(FILE)));

        Files.delete(file().resolve("in the way"));
        Files.delete(file());
        plugin.shutdown();
        assertEquals(Optional.of("staff"), saved().getPlayerChannel(ALICE));
    }

    private void start(long delay) {
        plugin.userCacheStore = new UserCacheStore(plugin, delay);
        plugin.start();
    }

    @NotNull
    private Path file() {
        return plugin.getConfigDirectory().resolve(FILE);
    }

    /**
     * What the plugin has after the next start
     */
    @NotNull
    private UserCache saved() {
        return new UserCacheStore(plugin).load();
    }

    /**
     * The contents of the files that were set aside
     */
    @NotNull
    private List<String> setAside() throws IOException {
        try (Stream<Path> files = Files.list(plugin.getConfigDirectory())) {
            return files.map(path -> path.getFileName().toString()).filter(name -> name.startsWith("user_cache_broken"))
                    .map(plugin::read).toList();
        }
    }

    private void waitForFile() {
        waitFor(() -> Files.exists(file()));
    }

    private static void waitFor(@NotNull BooleanSupplier condition) {
        for (int i = 0; i < 1000 && !condition.getAsBoolean(); i++) {
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
        assertTrue(condition.getAsBoolean(), "It took too long");
    }

}

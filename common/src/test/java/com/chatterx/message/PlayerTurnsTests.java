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

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class PlayerTurnsTests {

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private final List<String> said = new CopyOnWriteArrayList<>();
    private PlayerTurns turns = new PlayerTurns();

    @Test
    public void aMessageWaitsForTheOneBeforeIt() {
        final CompletableFuture<Void> slow = new CompletableFuture<>();
        say(alice, "first", slow);
        say(alice, "second", done());
        say(alice, "third", done());
        assertEquals(List.of("first"), said);

        slow.complete(null);
        assertEquals(List.of("first", "second", "third"), said);
    }

    @Test
    public void otherPlayersDoNotWait() {
        say(alice, "slow", new CompletableFuture<>());
        say(bob, "quick", done());

        assertEquals(List.of("slow", "quick"), said);
    }

    @Test
    public void aMessageThatFailsDoesNotStopTheNextOnes() {
        final CompletableFuture<Void> failed = say(alice, "broken", CompletableFuture.failedFuture(new IllegalStateException()));
        turns.run(alice, () -> {
            throw new IllegalStateException();
        });
        say(alice, "next", done());

        assertEquals(List.of("broken", "next"), said);
        assertEquals(true, failed.isCompletedExceptionally());
    }

    @Test
    public void aMessageThatNeverEndsHoldsTheNextOnlyForAWhile() throws Exception {
        turns = new PlayerTurns(50);
        say(alice, "stuck", new CompletableFuture<>());
        final CompletableFuture<Void> next = say(alice, "next", done());
        assertFalse(next.isDone());

        next.get(5, TimeUnit.SECONDS);
        assertEquals(List.of("stuck", "next"), said);
    }

    @NotNull
    private CompletableFuture<Void> say(@NotNull UUID player, @NotNull String text, @NotNull CompletableFuture<Void> message) {
        return turns.run(player, () -> {
            said.add(text);
            return message;
        });
    }

    @NotNull
    private static CompletableFuture<Void> done() {
        return CompletableFuture.completedFuture(null);
    }

}

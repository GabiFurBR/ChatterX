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

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Keeps what a player says in order while other plugins are asked about it: a message only starts when the one before
 * it, of the same player, is done
 */
public class PlayerTurns {

    private static final long PATIENCE_MILLIS = 5000;

    private final Map<UUID, CompletableFuture<Void>> last = new ConcurrentHashMap<>();
    private final long patience;

    public PlayerTurns() {
        this(PATIENCE_MILLIS);
    }

    PlayerTurns(long patience) {
        this.patience = patience;
    }

    /**
     * @param message starts the message, and completes when it is done
     * @return completes together with the message
     */
    @NotNull
    public CompletableFuture<Void> run(@NotNull UUID player, @NotNull Supplier<CompletableFuture<Void>> message) {
        final CompletableFuture<Void> turn = new CompletableFuture<>();
        final CompletableFuture<Void> last = this.last.put(player, turn);
        final CompletableFuture<Void> before = last == null ? CompletableFuture.completedFuture(null) : last;
        final CompletableFuture<Void> said = before.thenCompose(ignored -> message.get());

        // A message that is never done holds the next one only for a while
        before.thenRun(() -> said.copy().completeOnTimeout(null, patience, TimeUnit.MILLISECONDS)
                .whenComplete((ignored, error) -> {
                    this.last.remove(player, turn);
                    turn.complete(null);
                }));
        return said;
    }

}

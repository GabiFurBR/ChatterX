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

package com.chatterx.filter;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;

/**
 * What each player said lately. Safe to use from the several threads that servers read chat with.
 */
final class RecentMessages {

    private static final int MESSAGES_BETWEEN_CLEANUPS = 1_000;

    private final Map<UUID, List<Message>> messages = new ConcurrentHashMap<>();
    private final AtomicInteger added = new AtomicInteger();
    private final int perPlayer;
    private final long keepMillis;
    private final LongSupplier millis;

    /**
     * @param perPlayer  how many messages of each player to keep, at most
     * @param keepMillis how long to keep each message
     * @param millis     the clock
     */
    RecentMessages(int perPlayer, long keepMillis, @NotNull LongSupplier millis) {
        this.perPlayer = Math.max(0, perPlayer);
        this.keepMillis = keepMillis;
        this.millis = millis;
    }

    /**
     * @return the latest messages of a player, oldest first
     */
    @NotNull
    List<String> of(@NotNull UUID player) {
        final long now = millis.getAsLong();
        return messages.getOrDefault(player, List.of()).stream()
                .filter(message -> !isOld(message, now))
                .map(Message::text)
                .toList();
    }

    void add(@NotNull UUID player, @NotNull String text) {
        final long now = millis.getAsLong();
        messages.compute(player, (id, previous) -> {
            final List<Message> sent = new ArrayList<>(previous == null ? List.of() : previous);
            sent.add(new Message(text, now));
            return List.copyOf(sent.subList(Math.max(0, sent.size() - perPlayer), sent.size()));
        });
        if (added.incrementAndGet() % MESSAGES_BETWEEN_CLEANUPS == 0) {
            messages.values().removeIf(sent -> sent.stream().allMatch(message -> isOld(message, now)));
        }
    }

    /**
     * @return how many players are in memory
     */
    int players() {
        return messages.size();
    }

    private boolean isOld(@NotNull Message message, long now) {
        return now - message.sentAt() >= keepMillis;
    }

    private record Message(@NotNull String text, long sentAt) {
    }

}

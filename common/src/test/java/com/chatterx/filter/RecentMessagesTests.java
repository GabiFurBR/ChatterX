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

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RecentMessagesTests {

    private final AtomicLong clock = new AtomicLong();

    @Test
    public void onlyTheNewestMessagesAreKept() {
        final RecentMessages recent = new RecentMessages(2, 1_000, clock::get);
        final UUID player = UUID.randomUUID();
        recent.add(player, "a");
        recent.add(player, "b");
        recent.add(player, "c");

        assertEquals(List.of("b", "c"), recent.of(player));
        assertEquals(List.of(), recent.of(UUID.randomUUID()));
    }

    @Test
    public void playersWhoStoppedTalkingAreForgotten() {
        final RecentMessages recent = new RecentMessages(5, 30_000, clock::get);
        for (int i = 0; i < 10_000; i++) {
            recent.add(UUID.randomUUID(), "oi");
        }
        clock.addAndGet(31_000);
        final UUID player = UUID.randomUUID();
        for (int i = 0; i < 2_000; i++) {
            recent.add(player, "oi");
        }

        assertTrue(recent.players() < 100, () -> recent.players() + " players in memory");
        assertEquals(5, recent.of(player).size());
    }

}

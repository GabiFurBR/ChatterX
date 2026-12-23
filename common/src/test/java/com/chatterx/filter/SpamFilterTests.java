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

import com.chatterx.user.OnlineUser;
import com.chatterx.user.TestOnlineUser;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * With the default settings: 3 messages every 4 seconds.
 */
public class SpamFilterTests {

    private final AtomicLong clock = new AtomicLong(1_000_000);
    private final SpamFilter filter = new SpamFilter(SpamFilter.getDefaultSettings(), clock::get);
    private final OnlineUser player = new TestOnlineUser();

    @Test
    public void onlyTheNumberOfMessagesInTheSettingsIsAllowed() {
        assertTrue(say(player));
        assertTrue(say(player));
        assertTrue(say(player));
        assertFalse(say(player));
        assertTrue(say(new TestOnlineUser()), "Other players are not affected");
    }

    @Test
    public void eachMessageCountsForThePeriod() {
        assertTrue(say(player));
        clock.addAndGet(2_000);
        assertTrue(say(player));
        assertTrue(say(player));

        clock.addAndGet(1_999);
        assertFalse(say(player));
        clock.addAndGet(1);
        assertTrue(say(player), "The first message is 4 seconds old");
        assertFalse(say(player), "The other two are 2 seconds old");
        clock.addAndGet(2_000);
        assertTrue(say(player));
    }

    @Test
    public void aLongConversationIsNotSpam() {
        for (int i = 0; i < 200; i++) {
            assertTrue(say(player), "Message " + i);
            clock.addAndGet(1_400);
        }
    }

    private boolean say(@NotNull OnlineUser player) {
        if (!filter.isAllowed(player, "oi")) {
            return false;
        }
        filter.onAccepted(player, "oi");
        return true;
    }

}

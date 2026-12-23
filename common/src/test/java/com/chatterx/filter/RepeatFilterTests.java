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

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class RepeatFilterTests {

    private static final String OFFER = "vendo diamante barato na minha loja";

    private final AtomicLong clock = new AtomicLong(1_000_000);
    private final RepeatFilter.RepeatFilterSettings settings =
            (RepeatFilter.RepeatFilterSettings) RepeatFilter.getDefaultSettings();
    private final RepeatFilter filter = new RepeatFilter(settings, clock::get);
    private final OnlineUser player = new TestOnlineUser();

    @Test
    public void aLongMessageCanBeRepeatedOnlyAfterThePeriod() {
        assertTrue(say(player, OFFER));
        assertFalse(say(player, OFFER));
        assertFalse(say(player, OFFER.toUpperCase(Locale.ROOT)));

        clock.addAndGet(29_000);
        assertFalse(say(player, OFFER));

        clock.addAndGet(2_000);
        assertTrue(say(player, OFFER));
    }

    @Test
    public void aShortAnswerCanBeRepeatedUpToThreeTimes() {
        assertTrue(say(player, "gg"));
        assertTrue(say(player, "boa partida"));
        assertTrue(say(player, "gg"));
        assertTrue(say(player, "GG"));
        assertFalse(say(player, "gg"));

        clock.addAndGet(31_000);
        assertTrue(say(player, "gg"));
    }

    @Test
    public void laughterIsAShortAnswer() {
        assertTrue(say(player, "kkkkkkkkkkkk"));
        assertTrue(say(player, "kkkkkkkkkkkk"));
        assertTrue(say(player, "kkkkkkkkkkkk"));
        assertFalse(say(player, "kkkkkkkkkkkk"));
    }

    @Test
    public void afterEnoughOtherMessagesItIsNotARepetition() {
        assertTrue(say(player, OFFER));
        for (int i = 0; i < settings.previousMessagesToCheck; i++) {
            assertTrue(say(player, "outro assunto " + i));
        }
        assertTrue(say(player, OFFER));
    }

    @Test
    public void withoutAPeriodOnlyTheNumberOfMessagesCounts() {
        settings.periodSeconds = 0;
        final RepeatFilter filter = new RepeatFilter(settings, clock::get);
        filter.onAccepted(player, OFFER);

        clock.addAndGet(10 * 60_000);
        assertFalse(filter.isAllowed(player, OFFER));
    }

    @Test
    public void playersCanSayTheSameThing() {
        assertTrue(say(player, OFFER));
        assertTrue(say(new TestOnlineUser(), OFFER));
    }

    @Test
    public void manyPlayersCanTalkAtTheSameTime() {
        final List<OnlineUser> players = IntStream.range(0, 20_000).mapToObj(i -> (OnlineUser) new TestOnlineUser())
                .toList();
        players.parallelStream().forEach(player -> say(player, OFFER));

        assertEquals(0, players.stream().filter(player -> filter.isAllowed(player, OFFER)).count());
    }

    /**
     * What happens to a message that no other filter stops.
     */
    private boolean say(@NotNull OnlineUser player, @NotNull String message) {
        if (!filter.isAllowed(player, message)) {
            return false;
        }
        filter.onAccepted(player, message);
        return true;
    }

}

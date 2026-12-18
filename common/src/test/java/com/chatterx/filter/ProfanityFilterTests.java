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
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class ProfanityFilterTests {

    private static ProfanityFilterer filterer;

    @BeforeAll
    static void loadPythonFilter() {
        try {
            filterer = new ProfanityFilterer(
                    new ProfanityFilterer.ProfanityFilterSettings(
                            "", ProfanityFilterer.ProfanityFilterMode.TOLERANCE, 0.8d
                    )
            );
        } catch (Throwable e) {
            // The filter runs a Python model through jep, which is optional on servers too
            Assumptions.abort("Needs Python with jep and alt-profanity-check installed: " + e);
        }
    }

    @Test
    public void givenSentenceContainingProfanity_testIsProfane() {
        final OnlineUser dummyPlayer = new TestOnlineUser();
        Assertions.assertFalse(filterer.isAllowed(dummyPlayer, "This is a fucking test sentence"));
        Assertions.assertFalse(filterer.isAllowed(dummyPlayer, "Shit"));
    }

    @Test
    public void givenNormalSentences_testIsNotProfane() {
        final OnlineUser dummyPlayer = new TestOnlineUser();
        Assertions.assertTrue(filterer.isAllowed(dummyPlayer, "AHOJ"));
        Assertions.assertTrue(filterer.isAllowed(dummyPlayer, "Hello"));
    }

    @Test
    public void givenObfuscatedProfanity_testIsProfane() {
        final OnlineUser dummyPlayer = new TestOnlineUser();
        Assertions.assertFalse(filterer.isAllowed(dummyPlayer, "You're a fuck1ng idiot"));
        Assertions.assertFalse(filterer.isAllowed(dummyPlayer, "Shut the h3ll up"));
    }

    @Test
    public void givenScunthorpe_testIsNotProfane() {
        final OnlineUser dummyPlayer = new TestOnlineUser();
        Assertions.assertTrue(filterer.isAllowed(dummyPlayer, "Scunthorpe"));
    }

    @Test
    public void givenLeetSpeak_testIsNotProfane() {
        final OnlineUser dummyPlayer = new TestOnlineUser();
        Assertions.assertTrue(filterer.isAllowed(dummyPlayer, "1337"));
    }
}

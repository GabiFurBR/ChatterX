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

import com.chatterx.user.TestOnlineUser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

public class CapsFilterTests {

    CapsFilter capsFilter50Percent = new CapsFilter(new CapsFilter.CapsFilterSettings(0.5));
    CapsFilter capsFilter25Percent = new CapsFilter(new CapsFilter.CapsFilterSettings(0.25));
    CapsFilter capsFilter100Percent = new CapsFilter(new CapsFilter.CapsFilterSettings(1.0));
    CapsFilter defaultFilter = new CapsFilter(CapsFilter.getDefaultSettings());

    @Test
    public void testCapsFilter_50PercentCaps_FullCaps() {
        Assertions.assertFalse(capsFilter50Percent.isAllowed(new TestOnlineUser(), "THIS IS A TEST MESSAGE"));
    }

    @Test
    public void testCapsFilter_50PercentCaps_LowerCase() {
        Assertions.assertTrue(capsFilter50Percent.isAllowed(new TestOnlineUser(), "this is a test message"));
    }

    @Test
    public void testCapsFilter_50PercentCaps_HalfCaps() {
        Assertions.assertTrue(capsFilter50Percent.isAllowed(new TestOnlineUser(), "this is a TEST MESSAGE"));
    }

    @Test
    public void testCapsFilter_25PercentCaps_FullCaps() {
        Assertions.assertFalse(capsFilter25Percent.isAllowed(new TestOnlineUser(), "THIS IS A TEST MESSAGE"));
    }

    @Test
    public void testCapsFilter_25PercentCaps_LowerCase() {
        Assertions.assertTrue(capsFilter25Percent.isAllowed(new TestOnlineUser(), "this is a test message"));
    }

    @Test
    public void testCapsFilter_25PercentCaps_HalfCaps() {
        Assertions.assertFalse(capsFilter25Percent.isAllowed(new TestOnlineUser(), "this is a TEST MESSAGE"));
    }

    @Test
    public void testCapsFilter_100PercentCaps_FullCaps() {
        Assertions.assertTrue(capsFilter100Percent.isAllowed(new TestOnlineUser(), "THIS IS A TEST MESSAGE"));
    }

    @Test
    public void testCapsFilter_100PercentCaps_LowerCase() {
        Assertions.assertTrue(capsFilter100Percent.isAllowed(new TestOnlineUser(), "this is a test message"));
    }

    @Test
    public void testCapsFilter_100PercentCaps_HalfCaps() {
        Assertions.assertTrue(capsFilter100Percent.isAllowed(new TestOnlineUser(), "this is a TEST MESSAGE"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"OI", "BOM DIA GENTE", "LOL WTF", "ONDE FICA A MINA", "FELIZ ANIVERSÁRIO!", "С НОВЫМ ГОДОМ"})
    public void aShortMessageCanBeAllInCapitals(String message) {
        Assertions.assertTrue(defaultFilter.isAllowed(new TestOnlineUser(), message));
    }

    @ParameterizedTest
    @ValueSource(strings = {"KKKKKK", "KKKKKKKKKKKKKKKKKKKKKKKK", "HAHAHAHAHAHAHAHAHAHA", "AAAAAAAAAAAAAAAAAAAAAH",
            "MEU DEUS KKKKKKKKKKKKKKKKKKKK", "ganhei a partida KKKKKKKKKKKKKKKKKKKK"})
    public void laughterAndScreamsAreNotShouting(String message) {
        Assertions.assertTrue(defaultFilter.isAllowed(new TestOnlineUser(), message));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ALGUEM VENDE DIAMANTE POR FAVOR", "COMPREM NA MINHA LOJA KKKKKKK", "ВСЕМ ПРИВЕТ, КТО ПРОДАЁТ АЛМАЗЫ"})
    public void aLongMessageInCapitalsIsStopped(String message) {
        Assertions.assertFalse(defaultFilter.isAllowed(new TestOnlineUser(), message));
    }

    @Test
    public void theMinimumLengthCanBeChanged() {
        final CapsFilter.CapsFilterSettings settings = new CapsFilter.CapsFilterSettings(0.4);
        settings.minimumLength = 6;
        Assertions.assertFalse(new CapsFilter(settings).isAllowed(new TestOnlineUser(), "BOM DIA GENTE"));
    }

}

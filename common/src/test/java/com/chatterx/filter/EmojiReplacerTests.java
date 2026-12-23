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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class EmojiReplacerTests {

    private final EmojiReplacer.EmojiReplacerSettings settings =
            (EmojiReplacer.EmojiReplacerSettings) EmojiReplacer.getDefaultSettings();
    private final EmojiReplacer replacer = new EmojiReplacer(settings);

    @ParameterizedTest
    @CsvSource({"'oi :) blz','oi ☺ blz'", "':fire: quente','🔥 quente'", "'te <3','te ❤'", "'a:)b','a:)b'"})
    public void wordsAreReplaced(String message, String expected) {
        assertEquals(expected, replacer.replace(message));
    }

    @ParameterizedTest
    @CsvSource({"'oi  :)  blz','oi  ☺  blz'", "' oi ',' oi '", "' ',' '"})
    public void theSpacesOfTheMessageStay(String message, String expected) {
        assertEquals(expected, replacer.replace(message));
    }

    @Test
    public void upperAndLowerCaseCanBeTheSame() {
        settings.emoji = Map.of(":D", "😀", ":shrug:", "¯\\_(ツ)_/¯");
        assertEquals("😀 :d :SHRUG:", replacer.replace(":D :d :SHRUG:"));

        settings.caseInsensitive = true;
        assertEquals("😀 😀 ¯\\_(ツ)_/¯", replacer.replace(":D :d :SHRUG:"));
    }

}

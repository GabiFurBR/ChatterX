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

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Laughter and screams, such as KKKKKK, HAHAHA or AAAAAH: a single syllable, however long it is written.
 */
final class Laughter {

    private Laughter() {
    }

    /**
     * @return the message with each laugh cut down to its first two letters
     */
    @NotNull
    static String shorten(@NotNull String message) {
        return Arrays.stream(message.split(" ", -1))
                .map(word -> isLaughter(word) ? word.substring(0, 2) : word)
                .collect(Collectors.joining(" "));
    }

    private static boolean isLaughter(@NotNull String word) {
        if (word.length() <= 2) {
            return false;
        }
        final long letters = word.codePoints().filter(Character::isLetter)
                .map(Character::toUpperCase).distinct().count();
        return letters == 1 || letters == 2;
    }

}

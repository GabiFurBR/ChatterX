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

package com.chatterx.util;

import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * The servers that the owner writes in the configuration: a name, or a regular expression for many of them
 */
public final class ServerPattern {

    private static final Map<String, Pattern> PATTERNS = new ConcurrentHashMap<>();

    private ServerPattern() {
    }

    /**
     * @param pattern what the owner wrote. If it is not a regular expression, it is only a name.
     */
    public static boolean matches(@NotNull String pattern, @NotNull String server) {
        return pattern.equalsIgnoreCase(server)
                || PATTERNS.computeIfAbsent(pattern, ServerPattern::compile).matcher(server).matches();
    }

    @NotNull
    private static Pattern compile(@NotNull String pattern) {
        return Pattern.compile(pattern, Pattern.CASE_INSENSITIVE | (getProblem(pattern).isPresent() ? Pattern.LITERAL : 0));
    }

    /**
     * @return why this is not a regular expression, or empty if it is one
     */
    @NotNull
    public static Optional<String> getProblem(@NotNull String pattern) {
        try {
            Pattern.compile(pattern);
            return Optional.empty();
        } catch (PatternSyntaxException e) {
            return Optional.of(e.getDescription());
        }
    }

}

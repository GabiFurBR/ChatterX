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

package com.chatterx.config;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * A configuration file has a mistake. The message tells the owner of the server where it is and what is wrong.
 */
public class InvalidConfigException extends RuntimeException {

    /**
     * How the YAML reader tells where a problem is: the text, and the place in the next line
     */
    private static final Pattern YAML_PROBLEM = Pattern.compile("([^\\n]*)\\R *in [^\\n]*, line (\\d+), column");
    /**
     * How ConfigLib tells that an option has a value of the wrong type
     */
    private static final Pattern WRONG_VALUE = Pattern.compile("^Deserialization of value '(.*)' with type '[^']*' "
            + "for field '(?:\\w+ )*(\\S+) \\S+\\.(\\w+)' failed", Pattern.DOTALL);

    InvalidConfigException(@NotNull Path file, @NotNull String problem) {
        this(file, 0, problem, null);
    }

    private InvalidConfigException(@NotNull Path file, int line, @NotNull String problem, @Nullable Throwable cause) {
        super(file.getFileName() + (line > 0 ? ", line " + line : "") + ": " + problem, cause);
    }

    @NotNull
    static InvalidConfigException of(@NotNull Path file, @NotNull Throwable error) {
        final List<Throwable> causes = Stream.iterate(error, cause -> cause != null, Throwable::getCause).toList();
        if (causes.stream().anyMatch(CharacterCodingException.class::isInstance)) {
            return new InvalidConfigException(file, 0, "it must be saved as UTF-8", error);
        }

        String problem = "it could not be read";
        int line = 0;
        for (Throwable cause : causes) {
            final String message = String.valueOf(cause.getMessage());
            final List<MatchResult> places = YAML_PROBLEM.matcher(message).results().toList();
            if (!places.isEmpty()) {
                final MatchResult last = places.get(places.size() - 1);
                // For some problems, the place where the reader noticed it is already the next line
                line = Integer.parseInt((message.startsWith("while scanning") ? places.get(0) : last).group(2));
                problem = last.group(1).strip() + (message.startsWith("while constructing") ? ""
                        : ". Check the quotes, colons and spaces there and just above");
                break;
            }
            final Matcher value = WRONG_VALUE.matcher(message);
            if (value.find()) {
                final String option = value.group(3).replaceAll("([A-Z])", "_$1").toLowerCase(Locale.ROOT);
                line = findLine(file, option, value.group(1));
                problem = "'" + value.group(1) + "' is not valid for " + option + describe(value.group(2));
            } else if (message.contains("Valid values are: ")) {
                problem += ". " + message.substring(message.indexOf("Valid values are: "));
            } else if (cause instanceof IOException) {
                problem = cause.toString();
            }
        }
        return new InvalidConfigException(file, line, problem, error);
    }

    @NotNull
    private static String describe(@NotNull String type) {
        return switch (type) {
            case "boolean" -> ". It must be true or false";
            case "int", "long", "double" -> ". It must be a number";
            case "java.util.List" -> ". It must be a list";
            default -> "";
        };
    }

    private static int findLine(@NotNull Path file, @NotNull String option, @NotNull String value) {
        try {
            final List<String> lines = Files.readAllLines(file);
            for (int i = 0; i < lines.size(); i++) {
                final String line = lines.get(i).strip();
                if ((line.startsWith(option + ":") || line.startsWith("- " + option + ":")) && line.contains(value)) {
                    return i + 1;
                }
            }
        } catch (IOException e) {
            // The problem is explained without the line
        }
        return 0;
    }

}

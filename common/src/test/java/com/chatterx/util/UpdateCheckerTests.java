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

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class UpdateCheckerTests {

    /**
     * Modrinth lists the newest file first, which is not always the highest version
     */
    @ParameterizedTest
    @CsvSource({
            "1.0.1:release 1.0.0:release, 1.0.1",
            "1.0.2:release 1.1.0:release 1.0.0:release, 1.1.0",
            "1.10.0:release 1.9.0:release, 1.10.0",
            "2.0.0:beta 1.1.0-rc1:alpha 1.0.1:release, 1.0.1",
            "2.0.0-SNAPSHOT:release 1.0.1:release, 1.0.1",
            "2.0.0:beta, none",
            "'', none"
    })
    public void theHighestReleaseIsTheLatest(String versions, String expected) {
        final String body = Arrays.stream(versions.split(" ")).filter(version -> !version.isEmpty())
                .map(version -> """
                        {"game_versions":["1.21"],"id":"a","name":"ChatterX","version_number":"%s","changelog":\
                        "\\"version_number\\":\\"9.9.9\\"","version_type":"%s","status":"listed"}"""
                        .formatted((Object[]) version.split(":")))
                .collect(Collectors.joining(",", "[", "]"));
        assertEquals(expected, UpdateChecker.findLatest(body).map(Version::toString).orElse("none"));
    }

}

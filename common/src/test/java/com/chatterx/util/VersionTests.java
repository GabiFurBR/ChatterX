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

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class VersionTests {

    @Test
    public void comparesNumberByNumber() {
        Assertions.assertTrue(Version.fromString("1.10.0").compareTo(Version.fromString("1.9.3")) > 0);
        Assertions.assertTrue(Version.fromString("1.0.1").compareTo(Version.fromString("1.0")) > 0);
        Assertions.assertEquals(0, Version.fromString("1.0").compareTo(Version.fromString("1.0.0")));
    }

    @Test
    public void preReleaseComesBeforeRelease() {
        Assertions.assertTrue(Version.fromString("1.1.0-SNAPSHOT").compareTo(Version.fromString("1.1.0")) < 0);
        Assertions.assertTrue(Version.fromString("1.1.0-SNAPSHOT").compareTo(Version.fromString("1.0.0")) > 0);
    }

    @Test
    public void updateIsOnlyOfferedForNewerVersions() {
        final Version current = Version.fromString("1.0.0");
        Assertions.assertTrue(new UpdateChecker.Result(current, Version.fromString("1.0.0")).isUpToDate());
        Assertions.assertTrue(new UpdateChecker.Result(current, Version.fromString("0.9.0")).isUpToDate());
        Assertions.assertFalse(new UpdateChecker.Result(current, Version.fromString("1.0.1")).isUpToDate());
    }
}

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

package com.chatterx;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ConnectTests {

    @TempDir
    Path folder;
    private FakeChatterX plugin;

    @BeforeEach
    public void createPlugin() {
        plugin = new FakeChatterX(folder) {
            @Override
            public boolean isPluginPresent(@NotNull String dependency) {
                return dependency.equals("LuckPerms");
            }
        };
    }

    @Test
    public void aPluginThatIsInstalledIsUsed() {
        assertEquals(Optional.of("prefixes"), plugin.connect("LuckPerms", () -> "prefixes"));
        assertEquals(Optional.empty(), plugin.connect("BungeePerms", () -> "prefixes"));
        assertEquals(List.of(), plugin.logs);
    }

    @Test
    public void aPluginThatDidNotStartDoesNotStopChatterX() {
        for (Throwable problem : List.of(new IllegalStateException("LuckPerms is not loaded"), new NoClassDefFoundError("x"))) {
            plugin.logs.clear();
            assertEquals(Optional.empty(), plugin.connect("LuckPerms", () -> sneakyThrow(problem)));
            assertEquals(1, plugin.logs.size());
            assertTrue(plugin.logs.get(0).startsWith("WARNING LuckPerms is installed but did not start"), plugin.logs::toString);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> String sneakyThrow(@NotNull Throwable problem) throws T {
        throw (T) problem;
    }

}

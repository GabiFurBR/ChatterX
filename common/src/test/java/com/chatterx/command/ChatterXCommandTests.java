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

package com.chatterx.command;

import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import com.chatterx.util.UpdateChecker;
import com.chatterx.util.Version;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ChatterXCommandTests {

    @TempDir
    Path folder;

    @Test
    public void anUpdateIsShown() {
        assertEquals(List.of("ChatterX | A new version of ChatterX is available: v1.1.0 (running: v1.0.1)."),
                update("1.0.1", Optional.of("1.1.0")));
        assertEquals(List.of("ChatterX | You are running the latest version of ChatterX (v1.1.0)."),
                update("1.1.0", Optional.of("1.1.0")));
    }

    @Test
    public void withoutInternetItDoesNotSayThatItIsUpToDate() {
        assertEquals(List.of("ChatterX | Could not check for updates. This is ChatterX v1.0.1."),
                update("1.0.1", Optional.empty()));
    }

    @NotNull
    private List<String> update(@NotNull String current, @NotNull Optional<String> latest) {
        final FakeChatterX plugin = new FakeChatterX(folder) {
            @Override
            @NotNull
            public Version getVersion() {
                return Version.fromString(current);
            }

            @Override
            @NotNull
            public UpdateChecker getUpdateChecker() {
                return new UpdateChecker(getVersion()) {
                    @Override
                    @NotNull
                    public CompletableFuture<Optional<Result>> check() {
                        return CompletableFuture.completedFuture(latest.map(Version::fromString)
                                .map(version -> new Result(getVersion(), version)));
                    }
                };
            }
        };
        final FakeUser alice = plugin.start().join("Alice", "lobby");
        alice.operator = true;
        new ChatterXCommand(plugin).execute(alice, new String[]{"update"});
        return alice.texts();
    }

}

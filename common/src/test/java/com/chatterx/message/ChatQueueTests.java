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

package com.chatterx.message;

import com.chatterx.FakeChatterX;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ChatQueueTests {

    @TempDir
    Path folder;
    private final List<String> sent = new CopyOnWriteArrayList<>();

    @Test
    public void messagesGoInTheOrderInWhichTheyWereWritten() {
        final ChatQueue queue = new ChatQueue(new FakeChatterX(folder));
        final CompletableFuture<Runnable> slow = new CompletableFuture<>();
        queue.add(slow);
        queue.add(message("second"));
        queue.flush(50);
        assertEquals(List.of(), sent);

        slow.complete(() -> sent.add("first"));
        queue.flush(5000);
        assertEquals(List.of("first", "second"), sent);
    }

    @Test
    public void aMessageThatTakesTooLongLosesItsTurnButIsStillSent() {
        final ChatQueue queue = new ChatQueue(new FakeChatterX(folder), 50);
        final CompletableFuture<Runnable> stuck = new CompletableFuture<>();
        queue.add(stuck);
        queue.add(message("second"));
        queue.flush(5000);
        assertEquals(List.of("second"), sent);

        stuck.complete(() -> sent.add("first"));
        queue.flush(5000);
        assertEquals(List.of("second", "first"), sent);
    }

    @Test
    public void aProblemIsLoggedAndTheNextMessagesGo() {
        final FakeChatterX plugin = new FakeChatterX(folder);
        final ChatQueue queue = new ChatQueue(plugin);
        queue.add(CompletableFuture.failedFuture(new IllegalStateException("one")));
        queue.add(CompletableFuture.completedFuture(() -> {
            throw new IllegalStateException("two");
        }));
        queue.add(message("third"));
        queue.flush(5000);

        assertEquals(List.of("third"), sent);
        assertEquals(List.of("SEVERE A chat message could not be sent java.lang.IllegalStateException: one",
                "SEVERE A chat message could not be sent java.lang.IllegalStateException: two"), plugin.logs);
    }

    @Test
    public void whatIsLeftIsSentWhenThePluginStops() {
        final ChatQueue queue = new ChatQueue(new FakeChatterX(folder));
        for (int i = 0; i < 50; i++) {
            queue.add(message(String.valueOf(i)));
        }
        queue.close(5000);
        assertEquals(50, sent.size());

        queue.add(message("too late"));
        queue.flush(100);
        assertEquals(50, sent.size());
    }

    @NotNull
    private CompletableFuture<Runnable> message(@NotNull String text) {
        return CompletableFuture.completedFuture(() -> sent.add(text));
    }

}

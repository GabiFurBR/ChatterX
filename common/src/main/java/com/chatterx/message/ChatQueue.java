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

import com.chatterx.ChatterX;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;

/**
 * Sends messages one by one, in the order in which they were written, away from the thread of the server
 */
public class ChatQueue {

    private static final long PATIENCE_MILLIS = 5000;

    private final ChatterX plugin;
    private final long patience;
    private final ExecutorService thread = Executors.newSingleThreadExecutor(task -> {
        final Thread thread = new Thread(task, "ChatterX chat");
        thread.setDaemon(true);
        return thread;
    });

    public ChatQueue(@NotNull ChatterX plugin) {
        this(plugin, PATIENCE_MILLIS);
    }

    ChatQueue(@NotNull ChatterX plugin, long patience) {
        this.plugin = plugin;
        this.patience = patience;
    }

    /**
     * Keeps the place of a message in the queue while other plugins and placeholders are asked about it. If they
     * take too long, the next messages go first and this one goes when it is ready.
     *
     * @param message sends the message
     */
    public void add(@NotNull CompletableFuture<Runnable> message) {
        execute(() -> {
            try {
                message.get(patience, TimeUnit.MILLISECONDS).run();
            } catch (TimeoutException e) {
                message.whenComplete((late, error) -> execute(() -> {
                    if (error != null) {
                        throw error;
                    }
                    late.run();
                }));
            } catch (ExecutionException e) {
                throw e.getCause();
            }
        });
    }

    /**
     * Waits until the messages that are in the queue now are sent, or until the time is over
     */
    public void flush(long millis) {
        try {
            thread.submit(() -> {
            }).get(millis, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException | RejectedExecutionException e) {
            // Whoever is waiting has something else to do
        }
    }

    /**
     * Sends what is left, for at most this time, and stops
     */
    public void close(long millis) {
        flush(millis);
        thread.shutdownNow();
    }

    private void execute(@NotNull Task task) {
        try {
            thread.execute(() -> {
                try {
                    task.run();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (Throwable e) {
                    plugin.log(Level.SEVERE, "A chat message could not be sent", e);
                }
            });
        } catch (RejectedExecutionException e) {
            // The plugin has stopped
        }
    }

    @FunctionalInterface
    private interface Task {
        void run() throws Throwable;
    }

}

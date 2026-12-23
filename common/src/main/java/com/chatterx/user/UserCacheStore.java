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

package com.chatterx.user;

import com.chatterx.ChatterX;
import com.chatterx.user.UserCache.SpyColor;
import de.exlll.configlib.Configuration;
import de.exlll.configlib.YamlConfigurations;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiConsumer;
import java.util.logging.Level;

/**
 * Reads and writes the file of the {@link UserCache}. In a big network it has a line for each of many players, so it
 * is written away from the chat, and once for all the changes of a while.
 */
public class UserCacheStore {

    private static final String FILE = "user_cache.yml";
    private static final long DELAY_MILLIS = 30_000;

    private final ChatterX plugin;
    private final long delay;
    private final ScheduledThreadPoolExecutor thread;
    private final AtomicBoolean scheduled = new AtomicBoolean();
    private volatile boolean unsaved;
    private boolean explained;

    public UserCacheStore(@NotNull ChatterX plugin) {
        this(plugin, DELAY_MILLIS);
    }

    UserCacheStore(@NotNull ChatterX plugin, long delay) {
        this.plugin = plugin;
        this.delay = delay;
        this.thread = new ScheduledThreadPoolExecutor(1, task -> {
            final Thread thread = new Thread(task, "ChatterX user cache");
            thread.setDaemon(true);
            return thread;
        });
        this.thread.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
    }

    /**
     * Reads the file. A broken one does not stop the plugin: it is set aside, and what can be read stays.
     */
    @NotNull
    public UserCache.Editor load() {
        final UserCache.Editor cache = new UserCache.Editor();
        final Path file = plugin.getConfigDirectory().resolve(FILE);
        if (!Files.exists(file)) {
            return cache;
        }

        final List<String> problems = new ArrayList<>();
        try {
            final Saved saved = YamlConfigurations.load(file, Saved.class);
            read(saved.playerChannels, cache::setPlayerChannel, problems);
            read(saved.localSpies, (uuid, color) -> cache.localSpies.put(uuid, SpyColor.valueOf(color)), problems);
            read(saved.socialSpies, (uuid, color) -> cache.socialSpies.put(uuid, SpyColor.valueOf(color)), problems);
        } catch (RuntimeException e) {
            problems.add(e.getMessage());
        }
        if (!problems.isEmpty()) {
            setAside(file, problems);
        }
        return cache;
    }

    private static void read(@NotNull Map<String, String> lines, @NotNull BiConsumer<UUID, String> cache,
                             @NotNull List<String> problems) {
        lines.forEach((uuid, value) -> {
            try {
                cache.accept(UUID.fromString(uuid), value);
            } catch (IllegalArgumentException e) {
                problems.add(uuid + ": " + value);
            }
        });
    }

    private void setAside(@NotNull Path file, @NotNull List<String> problems) {
        final String shown = String.join(", ", problems.subList(0, Math.min(problems.size(), 5)))
                + (problems.size() > 5 ? " and " + (problems.size() - 5) + " more" : "");
        final Path aside = file.resolveSibling("user_cache_broken_"
                + DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").format(LocalDateTime.now()) + ".yml");
        try {
            Files.move(file, aside, StandardCopyOption.REPLACE_EXISTING);
            plugin.log(Level.WARNING, "Some of the channels and spies of the players could not be read, and those "
                    + "players are back to the default. The file was kept as " + aside.getFileName() + ". " + shown);
            unsaved = true;
        } catch (IOException e) {
            plugin.log(Level.WARNING, "Could not read " + FILE + ". " + shown, e);
        }
    }

    /**
     * Saves the changes in a while, with the ones that come until then
     */
    public void saveLater() {
        unsaved = true;
        if (scheduled.compareAndSet(false, true)) {
            try {
                thread.schedule(() -> {
                    scheduled.set(false);
                    save();
                }, delay, TimeUnit.MILLISECONDS);
            } catch (RejectedExecutionException e) {
                // The plugin has stopped, and nobody else will do it
                scheduled.set(false);
                save();
            }
        }
    }

    /**
     * Saves what is left, now, and stops
     */
    public void close() {
        thread.shutdown();
        scheduled.set(false);
        save();
    }

    private synchronized void save() {
        if (!unsaved) {
            return;
        }
        // From here on, a change may or may not get into the file, but it asks for another save
        unsaved = false;
        final Path file = plugin.getConfigDirectory().resolve(FILE);
        final Path written = file.resolveSibling(FILE + ".tmp");
        try {
            YamlConfigurations.save(written, Saved.class, new Saved(plugin.getUserCache()));
            // The file is always whole, even if the server stops halfway
            Files.move(written, file, StandardCopyOption.REPLACE_EXISTING);
            explained = false;
        } catch (IOException | RuntimeException e) {
            unsaved = true;
            if (!explained) {
                explained = true;
                plugin.log(Level.WARNING, "Could not save " + FILE + ". ChatterX will try again.", e);
            }
        }
    }

    /**
     * What is in the file. Everything is text, so that a mistake in a line does not take the others away.
     */
    @Configuration
    private static final class Saved {

        private Map<String, String> playerChannels = new LinkedHashMap<>();
        private Map<String, String> localSpies = new LinkedHashMap<>();
        private Map<String, String> socialSpies = new LinkedHashMap<>();

        private Saved() {
        }

        private Saved(@NotNull UserCache cache) {
            cache.playerChannels.forEach((uuid, channel) -> playerChannels.put(uuid.toString(), channel));
            cache.localSpies.forEach((uuid, color) -> localSpies.put(uuid.toString(), color.name()));
            cache.socialSpies.forEach((uuid, color) -> socialSpies.put(uuid.toString(), color.name()));
        }

    }

}

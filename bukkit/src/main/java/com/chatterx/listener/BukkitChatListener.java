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

package com.chatterx.listener;

import com.chatterx.BukkitChatterX;
import com.chatterx.user.BukkitUser;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Optional;

/**
 * Handles the chat after every other plugin, as some of those that mute players only do it at the highest priority
 */
public class BukkitChatListener implements Listener {

    private final BukkitChatterX plugin;
    private final PlayerListener players;
    private final ThreadLocal<Question> question = new ThreadLocal<>();

    public BukkitChatListener(@NotNull BukkitChatterX plugin, @NotNull PlayerListener players) {
        this.plugin = plugin;
        this.players = players;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent e) {
        final Question question = this.question.get();
        if (question != null && question.event == e) {
            question.answer = e.getMessage();
            // The server does not show this one, and plugins that only read what was said must not either
            e.setCancelled(true);
            return;
        }
        if (players.handlePlayerChat(BukkitUser.adapt(e.getPlayer(), plugin), e.getMessage())) {
            e.setCancelled(true);
        }
    }

    /**
     * Shows a text to the other plugins as something that the player says in the chat
     *
     * @return the text to say, or empty if another plugin stopped it
     */
    @NotNull
    public Optional<String> ask(@NotNull Player player, @NotNull String text) {
        final Question before = question.get();
        final Question asked = new Question(new AsyncPlayerChatEvent(!plugin.getServer().isPrimaryThread(), player, text,
                new HashSet<>(plugin.getServer().getOnlinePlayers())));
        question.set(asked);
        try {
            plugin.getServer().getPluginManager().callEvent(asked.event);
        } finally {
            question.set(before);
        }
        return Optional.ofNullable(asked.answer);
    }

    private static final class Question {
        private final AsyncPlayerChatEvent event;
        @Nullable
        private String answer;

        private Question(@NotNull AsyncPlayerChatEvent event) {
            this.event = event;
        }
    }

}

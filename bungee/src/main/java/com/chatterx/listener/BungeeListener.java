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

import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.ChatEvent;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.ServerSwitchEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;
import net.md_5.bungee.event.EventPriority;
import com.chatterx.ChatterX;
import com.chatterx.user.BungeeUser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public class BungeeListener extends PlayerListener implements Listener {

    // After every other plugin, as those that mute players can do it at any of the usual priorities
    private static final byte LAST = EventPriority.HIGHEST + 1;

    private final ThreadLocal<Question> question = new ThreadLocal<>();

    public BungeeListener(@NotNull ChatterX plugin) {
        super(plugin);
    }

    @EventHandler(priority = LAST)
    public void onPlayerChat(ChatEvent e) {
        if (e.isCommand() || e.isCancelled() || !(e.getSender() instanceof ProxiedPlayer player)) {
            return;
        }

        final Question question = this.question.get();
        if (question != null && question.event == e) {
            question.answer = e.getMessage();
            e.setCancelled(true);
            return;
        }
        if (handlePlayerChat(BungeeUser.adapt(player, plugin), e.getMessage())) {
            e.setCancelled(true);
        }
    }

    /**
     * Shows a text to the other plugins as something that the player says in the chat
     *
     * @return the text to say, or empty if another plugin stopped it
     */
    @NotNull
    public Optional<String> ask(@NotNull ProxiedPlayer player, @NotNull String text) {
        final Question before = question.get();
        final Question asked = new Question(new ChatEvent(player, player.getServer(), text));
        question.set(asked);
        try {
            ProxyServer.getInstance().getPluginManager().callEvent(asked.event);
        } finally {
            question.set(before);
        }
        return Optional.ofNullable(asked.answer);
    }

    // The first one is when the player joins: before it, there is no server to choose the channel or show in the message
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerChangeServer(ServerSwitchEvent e) {
        final BungeeUser player = BungeeUser.adapt(e.getPlayer(), plugin);
        if (e.getFrom() == null) {
            super.handlePlayerJoin(player);
        } else {
            super.handlePlayerSwitchServer(player, player.getServerName());
        }
    }

    @EventHandler
    public void onPlayerQuitNetwork(PlayerDisconnectEvent e) {
        // Whoever never got to a server did not join
        if (e.getPlayer().getServer() != null) {
            super.handlePlayerQuit(BungeeUser.adapt(e.getPlayer(), plugin));
        }
    }

    private static final class Question {
        private final ChatEvent event;
        @Nullable
        private String answer;

        private Question(@NotNull ChatEvent event) {
            this.event = event;
        }
    }

}

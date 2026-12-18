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

import com.chatterx.ChatterX;
import com.chatterx.channel.Channel;
import com.chatterx.message.ChatMessage;
import com.chatterx.user.BukkitUser;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class BukkitListener extends PlayerListener implements Listener {

    public BukkitListener(@NotNull ChatterX plugin) {
        super(plugin);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent e) {
        // Verify they are in a channel
        final BukkitUser player = BukkitUser.adapt(e.getPlayer(), plugin);
        final Optional<Channel> channel = plugin.getUserCache().getPlayerChannel(player.getUuid())
                .flatMap(channelId -> plugin.getChannels().getChannel(channelId));
        if (channel.isEmpty()) {
            plugin.getLocales().sendMessage(player, "error_no_channel");
            return;
        }

        // Send the chat message, determine if the event should be canceled
        if (new ChatMessage(channel.get(), player, e.getMessage(), plugin).dispatch()) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlayerJoin(PlayerJoinEvent e) {
        final BukkitUser player = BukkitUser.adapt(e.getPlayer(), plugin);
        super.handlePlayerSwitchServer(player, player.getServerName());
        if (plugin.getSettings().getJoinAndQuitMessages().getJoin().isEnabled()
                || !plugin.getSettings().getJoinAndQuitMessages().getBroadcastScope().isPassThrough()) {
            e.setJoinMessage(null);
        }
        super.handlePlayerJoin(player);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent e) {
        if (plugin.getSettings().getJoinAndQuitMessages().getQuit().isEnabled()
                || !plugin.getSettings().getJoinAndQuitMessages().getBroadcastScope().isPassThrough()) {
            e.setQuitMessage(null);
        }
        super.handlePlayerQuit(BukkitUser.adapt(e.getPlayer(), plugin));
    }

}

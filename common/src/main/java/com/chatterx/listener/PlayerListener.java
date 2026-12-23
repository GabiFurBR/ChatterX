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

import lombok.AllArgsConstructor;
import com.chatterx.ChatterX;
import com.chatterx.channel.Channel;
import com.chatterx.config.Channels;
import com.chatterx.message.ChatMessage;
import com.chatterx.message.ConnectionMessage;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

@AllArgsConstructor
public abstract class PlayerListener {

    protected final ChatterX plugin;

    /**
     * Handle what a player says in the chat of the platform
     *
     * @return whether the platform must stop the message
     */
    public final boolean handlePlayerChat(@NotNull OnlineUser player, @NotNull String text) {
        final Channels channels = plugin.getChannels();
        final Optional<Channel> channel = channels.getChannel(plugin.getUserCache().getPlayerChannel(player.getUuid())
                .or(() -> channels.getServerDefaultChannel(player.getServerName()))
                .orElseGet(channels::getDefaultChannel));
        if (channel.isEmpty()) {
            // The channel is gone. What was meant for a few people is not said to everyone in the default channel
            plugin.getLocales().sendMessage(player, "error_no_channel");
            handlePlayerSwitchServer(player, player.getServerName());
            return true;
        }
        return new ChatMessage(channel.get(), player, text, plugin).dispatch();
    }

    /**
     * Handle server switches: the player may have to talk in another channel there
     */
    public final void handlePlayerSwitchServer(@NotNull OnlineUser player, @NotNull String newServer) {
        final Channels channels = plugin.getChannels();
        final Optional<Channel> current = plugin.getUserCache().getPlayerChannel(player.getUuid())
                .flatMap(channels::getChannel);
        channels.getChannel(channels.getServerDefaultChannel(newServer)
                        .or(() -> current.filter(channel -> !channel.isServerRestricted(newServer)).map(Channel::getId))
                        .orElseGet(channels::getDefaultChannel))
                .filter(channel -> current.isEmpty() || !channel.equals(current.get()))
                .ifPresent(channel -> plugin.editUserCache(cache -> cache
                        .switchPlayerChannel(player, channel.getId(), plugin)));
    }

    /**
     * Handle player joins. The player must already be in a server.
     */
    public final void handlePlayerJoin(@NotNull OnlineUser player) {
        handlePlayerSwitchServer(player, player.getServerName());
        new ConnectionMessage(player, ConnectionMessage.Type.JOIN, plugin).dispatch();
    }

    /**
     * Handle player quits
     */
    public final void handlePlayerQuit(@NotNull OnlineUser player) {
        new ConnectionMessage(player, ConnectionMessage.Type.QUIT, plugin).dispatch();
    }

}

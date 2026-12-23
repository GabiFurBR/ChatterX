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

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.chatterx.ChatterX;
import com.chatterx.user.VelocityUser;
import org.jetbrains.annotations.NotNull;

public class VelocityPlayerListener extends PlayerListener {

    public VelocityPlayerListener(@NotNull ChatterX plugin) {
        super(plugin);
    }

    // The first one is when the player joins: before it, there is no server to choose the channel or show in the message
    @Subscribe
    @SuppressWarnings("UnstableApiUsage")
    public void onPlayerChangeServer(ServerPostConnectEvent e) {
        final VelocityUser player = VelocityUser.adapt(e.getPlayer(), plugin);
        if (e.getPreviousServer() == null) {
            handlePlayerJoin(player);
        } else {
            handlePlayerSwitchServer(player, player.getServerName());
        }
    }

    @Subscribe
    public void onPlayerQuitNetwork(DisconnectEvent e) {
        if (e.getLoginStatus() == DisconnectEvent.LoginStatus.SUCCESSFUL_LOGIN) {
            handlePlayerQuit(VelocityUser.adapt(e.getPlayer(), plugin));
        }
    }

}

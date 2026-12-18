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

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.util.TriState;
import com.chatterx.ChatterX;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Velocity implementation of a cross-platform {@link OnlineUser}
 */
public class VelocityUser extends OnlineUser {

    private final com.velocitypowered.api.proxy.Player player;

    private VelocityUser(@NotNull Player player, @NotNull ChatterX plugin) {
        super(player.getUsername(), player.getUniqueId(), plugin);
        this.player = player;
    }

    @NotNull
    public static VelocityUser adapt(@NotNull Player player, @NotNull ChatterX plugin) {
        return new VelocityUser(player, plugin);
    }

    @Override
    public int getPing() {
        return (int) player.getPing();
    }

    @Override
    @NotNull
    public String getServerName() {
        final Optional<ServerConnection> connection = player.getCurrentServer();
        if (connection.isPresent()) {
            return connection.get().getServerInfo().getName();
        }
        return "";
    }

    @Override
    public int getPlayersOnServer() {
        return player.getCurrentServer().map(conn -> conn.getServer().getPlayersConnected().size()).orElse(0);
    }

    @Override
    @NotNull
    protected Optional<Boolean> getPermissionSetting(@NotNull String permission) {
        final TriState state = player.getPermissionValue(permission).toAdventureTriState();
        return state == TriState.NOT_SET ? Optional.empty() : Optional.of(state == TriState.TRUE);
    }

    @NotNull
    @Override
    public Audience getAudience() {
        return player;
    }

    @NotNull
    public Player getPlayer() {
        return player;
    }

}

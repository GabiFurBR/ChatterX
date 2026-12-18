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

import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.connection.Server;
import com.chatterx.ChatterX;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * Bungee implementation of a cross-platform {@link OnlineUser}
 */
public class BungeeUser extends OnlineUser {
    private final ProxiedPlayer player;

    private BungeeUser(@NotNull ProxiedPlayer player, @NotNull ChatterX plugin) {
        super(player.getName(), player.getUniqueId(), plugin);
        this.player = player;
    }

    /**
     * Adapts a bungee {@link ProxiedPlayer} to a cross-platform {@link OnlineUser} object
     *
     * @param player {@link ProxiedPlayer} to adapt
     * @param plugin the plugin instance
     * @return The {@link OnlineUser} object
     */
    @NotNull
    public static BungeeUser adapt(@NotNull ProxiedPlayer player, @NotNull ChatterX plugin) {
        return new BungeeUser(player, plugin);
    }

    @Override
    public int getPing() {
        return player.getPing();
    }

    @Override
    @NotNull
    public String getServerName() {
        return getConnectedTo().map(s -> s.getInfo().getName()).orElse("unknown");
    }

    @Override
    public int getPlayersOnServer() {
        return getConnectedTo().map(s -> s.getInfo().getPlayers().size()).orElse(0);
    }

    private Optional<Server> getConnectedTo() {
        return Optional.ofNullable(player.getServer());
    }

    /**
     * BungeeCord cannot tell a permission set to false from one that is not set, so only granted ones count.
     * This also finds permissions given by LuckPerms, which are not in {@link ProxiedPlayer#getPermissions()}.
     */
    @Override
    @NotNull
    protected Optional<Boolean> getPermissionSetting(@NotNull String permission) {
        return player.hasPermission(permission) ? Optional.of(true) : Optional.empty();
    }

    @NotNull
    public ProxiedPlayer getPlayer() {
        return player;
    }

}

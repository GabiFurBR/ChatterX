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

package com.chatterx.api;

import com.chatterx.BukkitChatterX;
import com.chatterx.ChatterX;
import com.chatterx.user.BukkitUser;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

@SuppressWarnings("unused")
public class BukkitChatterXAPI extends ChatterXAPI {

    private BukkitChatterXAPI(@NotNull ChatterX plugin) {
        super(plugin);
    }

    @NotNull
    public static BukkitChatterXAPI getInstance() {
        return (BukkitChatterXAPI) instance;
    }

    /**
     * @hidden
     */
    @ApiStatus.Internal
    public static void register(@NotNull BukkitChatterX plugin) {
        ChatterXAPI.instance = new BukkitChatterXAPI(plugin);
    }

    /**
     * Adapts a platform-specific Player object to a cross-platform Player object
     *
     * @param player Must be a platform-specific Player object, e.g. a Velocity Player
     * @return {@link BukkitUser}
     */
    @NotNull
    public BukkitUser adaptPlayer(@NotNull Player player) {
        return BukkitUser.adapt(player, plugin);
    }
}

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

package com.chatterx.placeholders;

import me.clip.placeholderapi.PlaceholderAPI;
import com.chatterx.user.BukkitUser;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

public class BukkitPlaceholderAPIReplacer implements PlaceholderReplacer {

    @Override
    public CompletableFuture<String> formatPlaceholders(@NotNull String placeholder, @NotNull OnlineUser player) {
        // The console is not a player: only placeholders about the server have a value for it
        return CompletableFuture.completedFuture(PlaceholderAPI.setPlaceholders(
                player instanceof BukkitUser user ? user.getPlayer() : null, placeholder));
    }

}

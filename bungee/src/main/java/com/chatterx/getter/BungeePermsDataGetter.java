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

package com.chatterx.getter;

import net.alpenblock.bungeeperms.BPPermission;
import net.alpenblock.bungeeperms.BungeePerms;
import net.alpenblock.bungeeperms.PermissionsManager;
import net.alpenblock.bungeeperms.User;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * A Data Getter that hooks with the BungeePerms API to fetch user prefixes / suffixes
 */
public class BungeePermsDataGetter extends DataGetter {

    private final PermissionsManager permissionsManager;

    public BungeePermsDataGetter() {
        super();
        permissionsManager = BungeePerms.getInstance().getPermissionsManager();
    }


    @Override
    public Optional<String> getPlayerPrefix(@NotNull OnlineUser player) {
        try {
            return Optional.of(permissionsManager.getMainGroup(getUser(player)).getPrefix());
        } catch (NullPointerException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> getPlayerSuffix(@NotNull OnlineUser player) {
        try {
            return Optional.of(permissionsManager.getMainGroup(getUser(player)).getSuffix());
        } catch (NullPointerException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> getPlayerGroupName(@NotNull OnlineUser player) {
        try {
            return Optional.of(permissionsManager.getMainGroup(getUser(player)).getName());
        } catch (NullPointerException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> getPlayerGroupDisplayName(@NotNull OnlineUser player) {
        try {
            return Optional.of(permissionsManager.getMainGroup(getUser(player)).getDisplay());
        } catch (NullPointerException e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> getTextFromNode(@NotNull OnlineUser player, @NotNull String nodePrefix) {
        final User user = getUser(player);
        if (user == null) {
            return Optional.empty();
        }
        final String prefix = nodePrefix + ".";
        // The permissions of the groups come first, then the ones of the player: the last one counts
        return user.getEffectivePerms(null, null).stream().map(BPPermission::getPermission)
                .filter(permission -> permission.length() > prefix.length()
                        && permission.regionMatches(true, 0, prefix, 0, prefix.length()))
                .reduce((first, last) -> last)
                .map(permission -> permission.substring(prefix.length()));
    }

    @Nullable

    private User getUser(OnlineUser player) {
        return permissionsManager.getUser(player.getUuid());
    }
}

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

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.PermissionNode;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * A Data Getter that hooks with the LuckPerms API to fetch user prefixes / suffixes
 */
public class LuckPermsDataGetter extends DataGetter {

    private final LuckPerms api;

    public LuckPermsDataGetter() {
        this(LuckPermsProvider.get());
    }

    LuckPermsDataGetter(@NotNull LuckPerms api) {
        this.api = api;
    }


    @Override
    public Optional<String> getPlayerPrefix(@NotNull OnlineUser player) {
        return getUser(player.getUuid()).flatMap(user -> Optional.ofNullable(
                user.getCachedData().getMetaData().getPrefix()
        ));
    }

    @Override
    public Optional<String> getPlayerSuffix(@NotNull OnlineUser player) {
        return getUser(player.getUuid()).flatMap(user -> Optional.ofNullable(
                user.getCachedData().getMetaData().getSuffix()
        ));
    }

    @Override
    public Optional<String> getPlayerGroupName(@NotNull OnlineUser player) {
        return getUser(player.getUuid()).flatMap(user -> {
            final Group group = api.getGroupManager().getGroup(user.getPrimaryGroup());
            if (group == null) {
                return Optional.empty();
            }
            return Optional.of(group.getName());
        });
    }

    @Override
    public Optional<String> getPlayerGroupDisplayName(@NotNull OnlineUser player) {
        return getUser(player.getUuid()).flatMap(user -> {
            final Group group = api.getGroupManager().getGroup(user.getPrimaryGroup());
            if (group == null) {
                return Optional.empty();
            }
            if (group.getDisplayName() == null) {
                return Optional.of(group.getName());
            }
            return Optional.of(group.getDisplayName());
        });
    }

    /**
     * The text can be the value of a meta with this name, or the end of a permission that starts with it
     */
    @Override
    public Optional<String> getTextFromNode(@NotNull OnlineUser player, @NotNull String nodePrefix) {
        return getUser(player.getUuid()).flatMap(user -> Optional.ofNullable(
                user.getCachedData().getMetaData().getMetaValue(nodePrefix)
        ).or(() -> getTextFromPermission(user, nodePrefix + ".")));
    }

    @NotNull
    private static Optional<String> getTextFromPermission(@NotNull User user, @NotNull String prefix) {
        // The permissions of the player come first, then the ones of each group. For the same text, the first one counts
        final Set<String> seen = new HashSet<>();
        for (PermissionNode node : user.resolveInheritedNodes(NodeType.PERMISSION, user.getQueryOptions())) {
            final String permission = node.getPermission();
            if (permission.length() > prefix.length() && permission.regionMatches(true, 0, prefix, 0, prefix.length())
                    && seen.add(permission.toLowerCase(Locale.ROOT)) && node.getValue()) {
                return Optional.of(permission.substring(prefix.length()));
            }
        }
        return Optional.empty();
    }

    private Optional<User> getUser(@NotNull UUID uuid) {
        return Optional.ofNullable(api.getUserManager().getUser(uuid));
    }
}

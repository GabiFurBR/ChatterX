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

import de.themoep.minedown.adventure.MineDown;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import com.chatterx.ChatterX;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.TestOnly;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Abstract cross-platform Player object
 */
public abstract class OnlineUser extends User {

    protected ChatterX plugin;

    protected OnlineUser(@NotNull String username, @NotNull UUID uuid, @NotNull ChatterX plugin) {
        super(username, uuid);
        this.plugin = plugin;
    }

    @TestOnly
    protected OnlineUser(@NotNull String username, @NotNull UUID uuid) {
        super(username, uuid);
    }

    /**
     * @return {@code false} for the console and for people who are not in the game, such as Discord users
     */
    public boolean isPlayer() {
        return true;
    }

    /**
     * @return {@code false} if another plugin hides the other player from this one, as vanish plugins do
     */
    public boolean canSee(@NotNull OnlineUser other) {
        return true;
    }

    /**
     * Return the player's ping
     *
     * @return the player's ping
     */
    public abstract int getPing();

    /**
     * Return the name of the server the player is connected to
     *
     * @return player's server name
     */
    @NotNull
    public abstract String getServerName();

    /**
     * Return the number of people on that player's server
     *
     * @return player count on the player's server
     */
    public abstract int getPlayersOnServer();

    /**
     * Prefix of every ChatterX permission.
     */
    public static final String PERMISSION_PREFIX = "chatterx.";

    /**
     * Prefix of the same permissions in HuskChat, still honoured so servers moving over keep their setup.
     */
    public static final String HUSKCHAT_PERMISSION_PREFIX = "huskchat.";

    /**
     * Check if the player has a permission. When a {@code chatterx.} permission is not set, its HuskChat
     * name ({@code huskchat.}) is checked instead.
     *
     * @param permission     the permission to check
     * @param allowByDefault whether to allow the permission by default if it is not set
     * @return whether the player has the permission
     */
    public final boolean hasPermission(@Nullable String permission, boolean allowByDefault) {
        return hasPermission(permission == null ? List.of() : List.of(permission), allowByDefault);
    }

    /**
     * Like {@link #hasPermission(String, boolean)}, for something with more than one permission: the first one that
     * is set counts.
     */
    public boolean hasPermission(@NotNull List<String> permissions, boolean allowByDefault) {
        return permissions.stream().flatMap(permission -> findPermissionSetting(permission).stream()).findFirst()
                .orElseGet(() -> allowByDefault || isOperator());
    }

    /**
     * Like {@link #hasPermission(String, boolean)}, but only a permission that was given counts: operators do
     * not get it automatically. For options such as silent joins, which an operator should not get by accident.
     */
    public boolean hasGivenPermission(@NotNull String permission) {
        return findPermissionSetting(permission).orElse(false);
    }

    @NotNull
    private Optional<Boolean> findPermissionSetting(@NotNull String permission) {
        return getPermissionSetting(permission).or(() -> permission.startsWith(PERMISSION_PREFIX)
                ? getPermissionSetting(HUSKCHAT_PERMISSION_PREFIX + permission.substring(PERMISSION_PREFIX.length()))
                : Optional.empty());
    }

    /**
     * @return the value set for this permission, or empty when it is not set
     */
    @NotNull
    protected Optional<Boolean> getPermissionSetting(@NotNull String permission) {
        return Optional.empty();
    }

    /**
     * @return whether permissions that are not set are granted to this player, like operators on Bukkit
     */
    protected boolean isOperator() {
        return false;
    }

    @NotNull
    public Audience getAudience() {
        return plugin.getAudience(getUuid());
    }

    public void sendMessage(@NotNull Component message) {
        getAudience().sendMessage(message);
    }

    public void sendMessage(@NotNull MineDown mineDown) {
        sendMessage(mineDown.toComponent());
    }
}

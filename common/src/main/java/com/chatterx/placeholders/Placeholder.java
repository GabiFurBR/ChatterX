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

import com.chatterx.ChatterX;
import com.chatterx.getter.DataGetter;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;

/**
 * The placeholders that ChatterX has without other plugins
 */
public enum Placeholder {
    NAME(
            (plugin, player) -> player.getName(),
            "username"
    ),
    FULL_NAME(
            (plugin, player) -> getPrefix(plugin.getDataGetter(), player) + "%name%"
                    + getSuffix(plugin.getDataGetter(), player),
            "fullname"
    ),
    PREFIX(
            (plugin, player) -> getPrefix(plugin.getDataGetter(), player),
            "role_prefix", "roleprefix"
    ),
    SUFFIX(
            (plugin, player) -> getSuffix(plugin.getDataGetter(), player),
            "role_suffix", "rolesuffix"
    ),
    ROLE(
            (plugin, player) -> plugin.getDataGetter().getPlayerGroupName(player).orElse(""),
            "role_name", "rolename"
    ),
    ROLE_DISPLAY_NAME(
            (plugin, player) -> plugin.getDataGetter().getPlayerGroupDisplayName(player).orElse(""),
            "roledisplayname"
    ),
    PING(
            (plugin, player) -> Integer.toString(player.getPing())
    ),
    UUID(
            (plugin, player) -> player.getUuid().toString()
    ),
    SERVER(
            (plugin, player) -> plugin.getSettings().getServerNameReplacement()
                    .getOrDefault(player.getServerName(), player.getServerName()),
            "server_name", "servername"
    ),
    LOCAL_PLAYERS_ONLINE(
            (plugin, player) -> Integer.toString(player.getPlayersOnServer()),
            "server_player_count", "serverplayercount"
    ),
    TIMESTAMP("yyyy/MM/dd HH:mm:ss"),
    CURRENT_TIME("HH:mm:ss", "time"),
    CURRENT_TIME_SHORT("HH:mm", "short_time"),
    CURRENT_DATE("yyyy/MM/dd", "date"),
    CURRENT_DATE_UK("dd/MM/yyyy", "british_date"),
    CURRENT_DATE_DAY("dd", "day"),
    CURRENT_MONTH("MM", "month", "current_date_month"),
    CURRENT_YEAR("yyyy", "year", "current_date_year");

    /**
     * Written by the owner of the server, who can use MineDown and other placeholders in them
     */
    private static final Set<Placeholder> FORMATS = EnumSet.of(FULL_NAME, PREFIX, SUFFIX, ROLE, ROLE_DISPLAY_NAME, SERVER);

    private final BiFunction<ChatterX, OnlineUser, String> value;
    private final Set<String> names = new HashSet<>();

    Placeholder(@NotNull BiFunction<ChatterX, OnlineUser, String> value, @NotNull String... aliases) {
        this.value = value;
        this.names.add(this.name().toLowerCase(Locale.ENGLISH));
        this.names.addAll(Set.of(aliases));
    }

    Placeholder(@NotNull String dateFormat, @NotNull String... aliases) {
        this((plugin, player) -> new SimpleDateFormat(dateFormat).format(new Date()), aliases);
    }

    /**
     * @param name the name without the {@code %} signs, such as {@code fullname}
     */
    @NotNull
    static Optional<Placeholder> find(@NotNull String name) {
        return Arrays.stream(values()).filter(placeholder -> placeholder.names.contains(name)).findFirst();
    }

    boolean isFormat() {
        return FORMATS.contains(this);
    }

    @NotNull
    String getValue(@NotNull ChatterX plugin, @NotNull OnlineUser player) {
        return value.apply(plugin, player);
    }

    @NotNull
    private static String getPrefix(@NotNull DataGetter getter, @NotNull OnlineUser player) {
        return getter.getPlayerPrefix(player).orElse("");
    }

    @NotNull
    private static String getSuffix(@NotNull DataGetter getter, @NotNull OnlineUser player) {
        return getter.getPlayerSuffix(player).orElse("");
    }

}

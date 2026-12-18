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

import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class PermissionTests {

    @Test
    public void unsetPermissionUsesTheDefault() {
        final OnlineUser user = user(Map.of(), false);
        Assertions.assertTrue(user.hasPermission("chatterx.command.msg", true));
        Assertions.assertFalse(user.hasPermission("chatterx.command.broadcast", false));
    }

    @Test
    public void huskChatPermissionIsUsedWhenTheChatterXOneIsNotSet() {
        final OnlineUser user = user(Map.of("huskchat.command.broadcast", true, "huskchat.command.msg", false), false);
        Assertions.assertTrue(user.hasPermission("chatterx.command.broadcast", false));
        Assertions.assertFalse(user.hasPermission("chatterx.command.msg", true));
    }

    @Test
    public void chatterXPermissionWinsOverTheHuskChatOne() {
        final OnlineUser user = user(Map.of("chatterx.command.broadcast", false, "huskchat.command.broadcast", true), false);
        Assertions.assertFalse(user.hasPermission("chatterx.command.broadcast", true));
    }

    @Test
    public void otherPermissionsHaveNoFallback() {
        final OnlineUser user = user(Map.of("huskchat.channel.staff.send", true), false);
        Assertions.assertFalse(user.hasPermission("staff.send", false));
        Assertions.assertTrue(user.hasPermission("huskchat.channel.staff.send", false));
    }

    @Test
    public void operatorsDoNotGetSilentJoinByAccident() {
        final OnlineUser operator = user(Map.of(), true);
        Assertions.assertTrue(operator.hasPermission("chatterx.command.broadcast", false));
        Assertions.assertFalse(operator.hasGivenPermission("chatterx.silent_join"));
        Assertions.assertTrue(user(Map.of("huskchat.silent_join", true), false).hasGivenPermission("chatterx.silent_join"));
    }

    private static OnlineUser user(@NotNull Map<String, Boolean> permissions, boolean operator) {
        return new OnlineUser("Tester", UUID.randomUUID()) {
            @Override
            public int getPing() {
                return 0;
            }

            @Override
            @NotNull
            public String getServerName() {
                return "test";
            }

            @Override
            public int getPlayersOnServer() {
                return 1;
            }

            @Override
            @NotNull
            protected Optional<Boolean> getPermissionSetting(@NotNull String permission) {
                return Optional.ofNullable(permissions.get(permission));
            }

            @Override
            protected boolean isOperator() {
                return operator;
            }

            @Override
            @NotNull
            public Audience getAudience() {
                return Audience.empty();
            }
        };
    }
}

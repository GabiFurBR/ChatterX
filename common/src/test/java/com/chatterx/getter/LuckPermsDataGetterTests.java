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

import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.cacheddata.CachedDataManager;
import net.luckperms.api.cacheddata.CachedMetaData;
import net.luckperms.api.model.user.User;
import net.luckperms.api.model.user.UserManager;
import net.luckperms.api.node.types.PermissionNode;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LuckPermsDataGetterTests {

    private static final String NODE = "chatterx.join_message";

    @TempDir
    Path folder;
    private FakeUser alice;
    private DataGetter getter;
    /**
     * The meta of the player, and the permissions of the player and then of the groups, as LuckPerms gives them
     */
    private final Map<String, String> meta = new HashMap<>();
    private final List<PermissionNode> permissions = new ArrayList<>();

    @BeforeEach
    public void createLuckPerms() {
        alice = new FakeChatterX(folder).start().join("Alice", "lobby");
        final CachedMetaData cachedMeta = fake(CachedMetaData.class, Map.of(
                "getMetaValue", arguments -> arguments.length == 1 ? meta.get((String) arguments[0]) : null));
        final CachedDataManager data = fake(CachedDataManager.class, Map.of("getMetaData", arguments -> cachedMeta));
        final User user = fake(User.class, Map.of("getCachedData", arguments -> data,
                "resolveInheritedNodes", arguments -> permissions));
        final UserManager users = fake(UserManager.class, Map.of(
                "getUser", arguments -> alice.getUuid().equals(arguments[0]) ? user : null));
        getter = new LuckPermsDataGetter(fake(LuckPerms.class, Map.of("getUserManager", arguments -> users)));
    }

    @Test
    public void aPermissionHasTheText() {
        assertEquals(Optional.empty(), getter.getTextFromNode(alice, NODE));
        give("chatterx.join_message", true);
        give("chatterx.join_messages.other", true);
        give("chatterx.join_message.", true);
        assertEquals(Optional.empty(), getter.getTextFromNode(alice, NODE));
        give("ChatterX.Join_Message.&a%name% has arrived v1.0!", true);
        give("chatterx.join_message.of the group", true);
        assertEquals(Optional.of("&a%name% has arrived v1.0!"), getter.getTextFromNode(alice, NODE));
        assertEquals(Optional.empty(), getter.getTextFromNode(alice, "chatterx.quit_message"));
    }

    @Test
    public void aTextTakenFromThePlayerIsNotUsed() {
        give("chatterx.join_message.of the group", false);
        give("chatterx.join_message.of the group", true);
        give("chatterx.join_message.of the default group", true);
        assertEquals(Optional.of("of the default group"), getter.getTextFromNode(alice, NODE));
    }

    @Test
    public void theMetaOfTheFirstVersionsStillCounts() {
        give("chatterx.join_message.of the group", true);
        meta.put(NODE, "of the meta");
        assertEquals(Optional.of("of the meta"), getter.getTextFromNode(alice, NODE));
    }

    @Test
    public void somebodyWithoutDataHasNoText() {
        final FakeUser bob = new FakeChatterX(folder).join("Bob", "lobby");
        assertEquals(Optional.empty(), getter.getTextFromNode(bob, NODE));
    }

    private void give(@NotNull String permission, boolean value) {
        permissions.add(fake(PermissionNode.class, Map.of("getPermission", arguments -> permission,
                "getKey", arguments -> permission, "getValue", arguments -> value)));
    }

    @NotNull
    private static <T> T fake(@NotNull Class<T> type, @NotNull Map<String, Function<Object[], Object>> methods) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class[]{type}, (proxy, method, arguments) ->
                methods.getOrDefault(method.getName(), none -> null).apply(arguments)));
    }

}

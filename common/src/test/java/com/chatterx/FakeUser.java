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

package com.chatterx;

import com.chatterx.user.OnlineUser;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * A player of the {@link FakeChatterX}, who remembers every message received.
 */
public class FakeUser extends OnlineUser {

    /**
     * Permissions that were set. A permission that is not here is "not set".
     */
    public final Map<String, Boolean> permissions = new ConcurrentHashMap<>();
    public volatile String server;
    public volatile boolean operator;
    /**
     * Runs before a message is received.
     */
    public volatile Consumer<Component> onMessage = message -> {
    };
    private final List<Component> received = new CopyOnWriteArrayList<>();
    private final Set<UUID> hidden = ConcurrentHashMap.newKeySet();

    FakeUser(@NotNull String name, @NotNull String server, @NotNull ChatterX plugin) {
        super(name, UUID.nameUUIDFromBytes(name.getBytes()), plugin);
        this.server = server;
    }

    @NotNull
    public FakeUser allow(@NotNull String... nodes) {
        for (String node : nodes) {
            permissions.put(node, true);
        }
        return this;
    }

    @NotNull
    public FakeUser deny(@NotNull String... nodes) {
        for (String node : nodes) {
            permissions.put(node, false);
        }
        return this;
    }

    /**
     * Hides a player from this one, as a vanish plugin does.
     */
    public void hide(@NotNull FakeUser player) {
        hidden.add(player.getUuid());
    }

    @Override
    public boolean canSee(@NotNull OnlineUser other) {
        return !hidden.contains(other.getUuid());
    }

    @NotNull
    public List<Component> received() {
        return List.copyOf(received);
    }

    /**
     * @return what the player reads in chat, one entry per message
     */
    @NotNull
    public List<String> texts() {
        return received.stream().map(Components::plain).toList();
    }

    /**
     * @return every click in the messages received, such as {@code run_command=/op Bob}
     */
    @NotNull
    public List<String> clicks() {
        return received.stream().flatMap(message -> Components.actions(message).stream())
                .filter(action -> !action.startsWith("hover ")).toList();
    }

    public void forget() {
        received.clear();
    }

    @Override
    public void sendMessage(@NotNull Component message) {
        onMessage.accept(message);
        received.add(message);
    }

    @Override
    public int getPing() {
        return 20;
    }

    @Override
    @NotNull
    public String getServerName() {
        return server;
    }

    @Override
    public int getPlayersOnServer() {
        return plugin.getOnlinePlayersOnServer(this).size();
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

}

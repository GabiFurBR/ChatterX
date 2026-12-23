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

package com.chatterx.message;

import com.chatterx.ChatterX;
import com.chatterx.channel.Channel.BroadcastScope;
import com.chatterx.config.Settings;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * Says that a player joined or left
 */
public class ConnectionMessage {

    private final OnlineUser player;
    private final Type type;
    private final ChatterX plugin;

    public ConnectionMessage(@NotNull OnlineUser player, @NotNull Type type, @NotNull ChatterX plugin) {
        this.player = player;
        this.type = type;
        this.plugin = plugin;
    }

    /**
     * Dispatch the join or quit message to be sent, if there is one
     */
    public void dispatch() {
        final Settings.JoinQuitSettings settings = plugin.getSettings().getJoinAndQuitMessages();
        final Settings.JoinQuitSettings.ConnectionMessage message = type == Type.JOIN ? settings.getJoin() : settings.getQuit();
        if (!message.isEnabled() || settings.getBroadcastScope() == BroadcastScope.PASSTHROUGH || isSilent()) {
            return;
        }
        final String format = getOwnFormat("chatterx").or(() -> getOwnFormat("huskchat")).orElse(message.getFormat());
        final boolean local = settings.getBroadcastScope().isOneOf(BroadcastScope.LOCAL, BroadcastScope.LOCAL_PASSTHROUGH);
        final List<OnlineUser> recipients = plugin.getOnlinePlayers().stream()
                .filter(online -> !local || online.getServerName().equals(player.getServerName()))
                .toList();

        plugin.getChatQueue().add(new Delivery(plugin)
                .send(recipients, plugin.getLocales().getConnectionMessage(player, format, plugin))
                .ready());
    }

    /**
     * @return whether the server must not show its own message about this
     */
    public boolean replacesServerMessage() {
        return !plugin.getSettings().getJoinAndQuitMessages().getBroadcastScope().isPassThrough() || isSilent();
    }

    private boolean isSilent() {
        return player.hasGivenPermission("chatterx.silent_" + type.id);
    }

    /**
     * @return the text of a permission such as {@code chatterx.join_message.%name% is here}
     */
    @NotNull
    private Optional<String> getOwnFormat(@NotNull String namespace) {
        return plugin.getDataGetter().getTextFromNode(player, namespace + "." + type.id + "_message");
    }

    public enum Type {
        JOIN("join"),
        QUIT("quit");

        private final String id;

        Type(@NotNull String id) {
            this.id = id;
        }
    }

}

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

package com.chatterx.discord;

import com.chatterx.ChatterX;
import com.chatterx.channel.Channel;
import com.chatterx.message.ChatMessage;
import com.chatterx.user.OnlineUser;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Somebody who talks from Discord. They have no permission in the game: all they can do is talk in the channel that the
 * owner of the server connected to theirs, through the filters and without any format.
 */
final class DiscordUser extends OnlineUser {

    private final Channel channel;
    private final String place;
    private final Consumer<Component> reply;

    /**
     * @param handle the name in Discord
     * @param place  the name of the channel in Discord
     * @param reply  answers this person in Discord
     */
    DiscordUser(@NotNull ChatterX plugin, @NotNull String id, @NotNull String handle, @NotNull String place,
                @NotNull Channel channel, @NotNull Consumer<Component> reply) {
        super(plugin.getSettings().getDiscord().getSpicord().getUsernameFormat().replace("%discord_handle%", handle),
                UUID.nameUUIDFromBytes(id.getBytes(StandardCharsets.UTF_8)), plugin);
        this.place = place;
        this.channel = channel;
        this.reply = reply;
    }

    /**
     * Shows a message of Discord in the game. There, every message is a single line.
     */
    void say(@NotNull String text) {
        final String line = text.replaceAll("\\s+", " ").replaceAll("[\\p{Cntrl}§]", "").strip();
        if (!line.isEmpty()) {
            new ChatMessage(channel, this, line, plugin).dispatch();
        }
    }

    @Override
    public boolean isPlayer() {
        return false;
    }

    @Override
    public int getPing() {
        return 0;
    }

    @Override
    @NotNull
    public String getServerName() {
        return "#" + place;
    }

    @Override
    public int getPlayersOnServer() {
        return 0;
    }

    @Override
    public boolean hasPermission(@NotNull List<String> permissions, boolean allowByDefault) {
        return allowByDefault || channel.getPermissions().getSend().filter(permissions::contains).isPresent();
    }

    @Override
    @NotNull
    public Audience getAudience() {
        return Audience.empty();
    }

    @Override
    public void sendMessage(@NotNull Component message) {
        reply.accept(message);
    }

}

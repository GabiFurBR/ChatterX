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

package com.chatterx.command;

import com.chatterx.ChatterX;
import com.chatterx.message.PrivateMessage;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

public class MessageCommand extends CommandBase {

    public MessageCommand(@NotNull ChatterX plugin) {
        super(
                "msg",
                plugin.getSettings().getMessageCommand().getMsgAliases(),
                plugin.getSettings().getMessageCommand().getGroupMessages().isEnabled()
                        ? "<player(s)> <message>" : "<player> <message>",
                plugin
        );
    }

    @Override
    public void onExecute(@NotNull OnlineUser player, @NotNull String[] args) {
        if (args.length < 2) {
            plugin.getLocales().sendMessage(player, "error_invalid_syntax", getUsage());
            return;
        }
        final String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        new PrivateMessage(player, List.of(args[0].split(",")), message, plugin).dispatch();
    }

    @Override
    @NotNull
    public List<String> onTabComplete(@NotNull OnlineUser player, @NotNull String[] args) {
        if (args.length > 1) {
            return List.of();
        }
        // Only the name after the last comma is still being written
        final String names = args.length == 1 ? args[0] : "";
        final int start = names.lastIndexOf(',') + 1;
        final String written = names.substring(0, start);
        final String name = names.substring(start);
        final List<String> alreadyWritten = List.of(written.split(","));
        return plugin.getOnlinePlayers().stream()
                .filter(online -> !online.equals(player) && player.canSee(online))
                .map(OnlineUser::getName)
                .filter(online -> startsWith(online, name))
                .filter(online -> alreadyWritten.stream().noneMatch(online::equalsIgnoreCase))
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .map(written::concat)
                .toList();
    }

}

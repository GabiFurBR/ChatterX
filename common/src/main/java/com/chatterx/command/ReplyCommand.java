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
import com.chatterx.user.ConsoleUser;
import com.chatterx.user.OnlineUser;
import com.chatterx.user.UserCache.Contact;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public class ReplyCommand extends CommandBase {

    public ReplyCommand(@NotNull ChatterX plugin) {
        super("msg.reply", plugin.getSettings().getMessageCommand().getReplyAliases(), "<message>", plugin);
    }

    @Override
    public void onExecute(@NotNull OnlineUser player, @NotNull String[] args) {
        if (args.length == 0) {
            plugin.getLocales().sendMessage(player, "error_invalid_syntax", getUsage());
            return;
        }

        final List<Contact> conversation = plugin.getUserCache().getConversation(player.getUuid());
        if (conversation.isEmpty()) {
            plugin.getLocales().sendMessage(player, "error_reply_no_messages");
            return;
        }

        final List<OnlineUser> people = conversation.stream().flatMap(contact -> find(player, contact).stream()).toList();
        if (people.isEmpty()) {
            plugin.getLocales().sendMessage(player, conversation.size() > 1
                    ? "error_reply_none_online" : "error_reply_not_online");
            return;
        }

        PrivateMessage.reply(player, people, String.join(" ", args), plugin).dispatch();
    }

    /**
     * Someone who hid after the conversation is not found. Someone who was already hidden can be answered.
     */
    @NotNull
    private Optional<OnlineUser> find(@NotNull OnlineUser player, @NotNull Contact contact) {
        if (ConsoleUser.isConsolePlayer(contact.uuid())) {
            return Optional.of(ConsoleUser.wrap(plugin));
        }
        return plugin.getPlayer(contact.uuid()).filter(online -> contact.hidden() || player.canSee(online));
    }

}

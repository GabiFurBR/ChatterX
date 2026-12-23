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
import com.chatterx.command.CommandBase;
import com.chatterx.command.SocialSpyCommand;
import com.chatterx.config.Locales;
import com.chatterx.config.Settings;
import com.chatterx.event.PrivateMessageEvent;
import com.chatterx.user.ConsoleUser;
import com.chatterx.user.OnlineUser;
import com.chatterx.user.UserCache;
import com.chatterx.user.UserCache.SpyColor;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Represents a private message to be sent to one or more players
 */
public class PrivateMessage {

    private static final String SPY_BYPASS_PERMISSION = "chatterx.command.socialspy.bypass";

    private final ChatterX plugin;
    private final Settings.MessageSettings settings;
    private final OnlineUser sender;
    private final List<OnlineUser> found;
    private final boolean group;
    private final String message;

    /**
     * A message to the players with these names, or whose names begin like this
     */
    public PrivateMessage(@NotNull OnlineUser sender, @NotNull List<String> targetUsernames, @NotNull String message,
                          @NotNull ChatterX plugin) {
        this(sender, targetUsernames.stream().flatMap(name -> find(sender, name, plugin).stream()).toList(),
                targetUsernames.stream().filter(name -> !name.isBlank()).count() > 1, message, plugin);
    }

    private PrivateMessage(@NotNull OnlineUser sender, @NotNull List<OnlineUser> found, boolean group,
                           @NotNull String message, @NotNull ChatterX plugin) {
        this.sender = sender;
        this.found = found;
        this.group = group;
        this.message = message;
        this.plugin = plugin;
        this.settings = plugin.getSettings().getMessageCommand();
    }

    /**
     * An answer to people who are already in a conversation with the sender
     */
    @NotNull
    public static PrivateMessage reply(@NotNull OnlineUser sender, @NotNull List<OnlineUser> people,
                                       @NotNull String message, @NotNull ChatterX plugin) {
        return new PrivateMessage(sender, people, people.size() > 1, message, plugin);
    }

    @NotNull
    private static Optional<OnlineUser> find(@NotNull OnlineUser sender, @NotNull String name, @NotNull ChatterX plugin) {
        return ConsoleUser.isConsolePlayer(name) ? Optional.of(ConsoleUser.wrap(plugin)) : plugin.findPlayer(sender, name);
    }

    /**
     * Dispatch the private message to be sent
     */
    public void dispatch() {
        final Locales locales = plugin.getLocales();

        // Verify that the player is not sending a message from a server where channel access is restricted
        if (settings.isServerRestricted(sender.getServerName())) {
            locales.sendMessage(sender, "error_message_restricted_server");
            return;
        }

        // Verify that the player is not sending a group message when they are turned off
        if (group && !settings.getGroupMessages().isEnabled()) {
            locales.sendMessage(sender, "error_group_messages_disabled");
            return;
        }

        if (found.isEmpty()) {
            locales.sendMessage(sender, group ? "error_players_not_found" : "error_player_not_found");
            return;
        }

        final List<OnlineUser> recipients = found.stream().distinct().filter(player -> !player.equals(sender)).toList();
        if (recipients.isEmpty()) {
            locales.sendMessage(sender, "error_cannot_message_self");
            return;
        }

        final int maxGroupMembers = settings.getGroupMessages().getMaxSize();
        if (recipients.size() > maxGroupMembers) {
            locales.sendMessage(sender, "error_group_messages_max", Integer.toString(maxGroupMembers));
            return;
        }

        // If the message is to be filtered, then perform filter checks (unless they have the bypass permission)
        plugin.filter(sender, message, plugin.getMessageFilters()).ifPresent(filtered -> plugin.getChatQueue().add(
                plugin.firePrivateMessageEvent(sender, new ArrayList<>(recipients), filtered)
                        .thenCompose(this::prepare)));
    }

    /**
     * Another plugin may have changed anything, even who receives the message
     */
    @NotNull
    private CompletableFuture<Runnable> prepare(@NotNull PrivateMessageEvent event) {
        final Delivery delivery = new Delivery(plugin);
        final OnlineUser from = event.getSender();
        final List<OnlineUser> to = List.copyOf(event.getRecipients());
        final String text = event.getMessage();
        if (event.isCancelled() || to.isEmpty()) {
            return delivery.ready();
        }

        // Whoever answers talks to everyone else in the conversation, first of all to who wrote
        final UserCache cache = plugin.getUserCache();
        cache.setConversation(from, to);
        to.forEach(player -> cache.setConversation(player, Stream.concat(Stream.of(from), to.stream())
                .filter(other -> !other.equals(player)).toList()));

        final Locales locales = plugin.getLocales();
        return delivery.run(() -> log(from, to, text))
                .send(List.of(from), locales.getOutboundMessage(from, to, text, plugin))
                .send(to, locales.getInboundMessage(from, to, text, plugin))
                .sendToSpies(getSpies(from, to), color -> locales.getSocialSpyMessage(color, from, to, text, plugin))
                .ready();
    }

    /**
     * @return who sees the conversation without being in it. Anyone who takes part can have the permission to keep it
     * private.
     */
    @NotNull
    private Map<OnlineUser, SpyColor> getSpies(@NotNull OnlineUser from, @NotNull List<OnlineUser> to) {
        final List<OnlineUser> people = Stream.concat(Stream.of(from), to.stream()).toList();
        if (!plugin.getSettings().getSocialSpy().isEnabled()
                || people.stream().anyMatch(player -> player.hasPermission(SPY_BYPASS_PERMISSION, false))) {
            return Map.of();
        }
        final Map<OnlineUser, SpyColor> spies = plugin.getUserCache().getSocialSpies(people, plugin);
        final CommandBase command = new SocialSpyCommand(plugin);
        spies.keySet().removeIf(spy -> {
            if (!command.canUse(spy)) {
                plugin.editUserCache(cache -> cache.removeSocialSpy(spy));
                return true;
            }
            return false;
        });
        return spies;
    }

    private void log(@NotNull OnlineUser from, @NotNull List<OnlineUser> to, @NotNull String text) {
        if (settings.isLogToConsole()) {
            plugin.log(Level.INFO, settings.getLogFormat()
                    .replace("%sender%", from.getName())
                    .replace("%receiver%", to.stream().map(OnlineUser::getName).collect(Collectors.joining(", ")))
                    + text);
        }
    }

}

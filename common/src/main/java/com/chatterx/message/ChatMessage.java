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
import com.chatterx.channel.Channel;
import com.chatterx.channel.Channel.BroadcastScope;
import com.chatterx.command.CommandBase;
import com.chatterx.command.LocalSpyCommand;
import com.chatterx.config.Locales;
import com.chatterx.config.Settings;
import com.chatterx.event.ChatMessageEvent;
import com.chatterx.user.ConsoleUser;
import com.chatterx.user.OnlineUser;
import com.chatterx.user.UserCache.SpyColor;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * Represents a message to be sent in a chat channel
 */
@Getter
public class ChatMessage {

    @Getter(AccessLevel.PRIVATE)
    private final ChatterX plugin;
    @Setter
    private Channel channel;
    @Setter
    private OnlineUser sender;
    @Setter
    private String message;

    public ChatMessage(@NotNull Channel channel, @NotNull OnlineUser sender, @NotNull String message,
                       @NotNull ChatterX plugin) {
        this.channel = channel;
        this.sender = sender;
        this.message = message;
        this.plugin = plugin;
    }

    /**
     * Dispatch the message to be sent
     *
     * @return true if the message should be canceled (thus not passed through)
     */
    public boolean dispatch() {
        if (!canSend()) {
            return true;
        }

        final Optional<String> filtered = plugin.filter(sender, message, plugin.getChannelFilters(channel));
        if (filtered.isEmpty()) {
            return true;
        }
        setMessage(filtered.get());

        // Non-passthrough messages should always be canceled in the proxy-specific code
        final boolean cancel = !channel.getBroadcastScope().isPassThrough();

        // The events API has no effect on what the backend shows of messages in passthrough channels.
        plugin.getChatQueue().add(plugin.fireChatMessageEvent(sender, message, channel.getId())
                .thenCompose(this::prepare));
        return cancel;
    }

    private boolean canSend() {
        final Locales locales = plugin.getLocales();
        if (!channel.canUserSend(sender)) {
            locales.sendMessage(sender, "error_no_permission_send", channel.getId());
            return false;
        }

        // Verify that the player is not sending a message from a server where channel access is restricted
        if (channel.isServerRestricted(sender.getServerName())) {
            locales.sendMessage(sender, "error_channel_restricted_server", channel.getId());
            return false;
        }

        // There's no point in allowing the console to send to local chat as it's not actually in any servers;
        // the message won't get sent to anyone
        if (sender instanceof ConsoleUser && isLocal()) {
            locales.sendMessage(sender, "error_console_local_scope");
            return false;
        }
        return true;
    }

    /**
     * Another plugin may have changed anything, even the channel: from here on, only the rules of that channel count
     */
    @NotNull
    private CompletableFuture<Runnable> prepare(@NotNull ChatMessageEvent event) {
        final Delivery delivery = new Delivery(plugin);
        if (event.isCancelled()) {
            return delivery.ready();
        }
        setSender(event.getSender());
        setMessage(event.getMessage());
        plugin.getChannels().getChannel(event.getChannelId()).ifPresent(this::setChannel);

        final Locales locales = plugin.getLocales();
        final List<OnlineUser> recipients = getRecipients();
        delivery.run(this::log);
        if (!recipients.isEmpty()) {
            delivery.send(recipients, locales.getChannelMessage(sender, channel, message, plugin));
        }
        return delivery.sendToSpies(getSpies(),
                        color -> locales.getLocalSpyMessage(color, sender, channel, message, plugin))
                .run(this::postToDiscord)
                .ready();
    }

    @NotNull
    private List<OnlineUser> getRecipients() {
        final Collection<OnlineUser> inScope = switch (channel.getBroadcastScope()) {
            case GLOBAL, GLOBAL_PASSTHROUGH -> plugin.getOnlinePlayers();
            case LOCAL, LOCAL_PASSTHROUGH -> plugin.getOnlinePlayersOnServer(sender);
            // No message recipients if the channel is exclusively passed through; let the backend handle it
            case PASSTHROUGH -> List.of();
        };
        return inScope.stream()
                .filter(player -> player.equals(sender) || channel.canUserReceive(player))
                .filter(player -> !channel.isServerRestricted(player.getServerName()))
                .toList();
    }

    /**
     * @return who sees the messages of local channels from another server
     */
    @NotNull
    private Map<OnlineUser, SpyColor> getSpies() {
        final Settings.LocalSpySettings settings = plugin.getSettings().getLocalSpy();
        if (!isLocal() || !settings.isEnabled()
                || settings.getExcludedLocalChannels().stream().anyMatch(channel.getId()::equalsIgnoreCase)) {
            return Map.of();
        }
        final Map<OnlineUser, SpyColor> spies = plugin.getUserCache().getLocalSpies(sender.getServerName(), plugin);
        final CommandBase command = new LocalSpyCommand(plugin);
        spies.keySet().removeIf(spy -> {
            if (!command.canUse(spy)) {
                plugin.editUserCache(cache -> cache.removeLocalSpy(spy));
                return true;
            }
            return spy.equals(sender);
        });
        return spies;
    }

    private boolean isLocal() {
        return channel.getBroadcastScope().isOneOf(BroadcastScope.LOCAL, BroadcastScope.LOCAL_PASSTHROUGH);
    }

    private void log() {
        if (channel.isLogToConsole()) {
            plugin.log(Level.INFO, plugin.getChannels().getChannelLogFormat()
                    .replace("%channel%", channel.getId().toUpperCase(Locale.ROOT))
                    .replace("%sender%", sender.getName()) + message);
        }
    }

    private void postToDiscord() {
        if (plugin.getSettings().getDiscord().isEnabled()) {
            plugin.getDiscordHook().ifPresent(hook -> hook.postMessage(this));
        }
    }

}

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
import com.chatterx.config.Settings;
import com.chatterx.event.BroadcastMessageEvent;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

/**
 * Represents a broadcast message to be sent to everyone
 */
public class BroadcastMessage {

    private final Settings.BroadcastSettings settings;
    private final OnlineUser sender;
    private final ChatterX plugin;
    private final String message;

    public BroadcastMessage(@NotNull OnlineUser sender, @NotNull String message, @NotNull ChatterX plugin) {
        this.sender = sender;
        this.plugin = plugin;
        this.settings = plugin.getSettings().getBroadcastCommand();
        this.message = message;
    }

    /**
     * Dispatch the broadcast message to be sent
     */
    public void dispatch() {
        plugin.getChatQueue().add(plugin.fireBroadcastMessageEvent(sender, message).thenCompose(this::prepare));
    }

    @NotNull
    private CompletableFuture<Runnable> prepare(@NotNull BroadcastMessageEvent event) {
        final Delivery delivery = new Delivery(plugin);
        if (event.isCancelled()) {
            return delivery.ready();
        }

        // If the message is to be filtered, then perform filter checks (unless they have the bypass permission)
        final Optional<String> filtered = plugin.filter(event.getSender(), event.getMessage(),
                plugin.getBroadcastFilters());
        filtered.ifPresent(text -> {
            delivery.send(plugin.getOnlinePlayers(), plugin.getLocales().getBroadcastMessage(text, plugin));
            if (settings.isLogToConsole()) {
                delivery.run(() -> plugin.log(Level.INFO, settings.getLogFormat() + text));
            }
        });
        return delivery.ready();
    }

}

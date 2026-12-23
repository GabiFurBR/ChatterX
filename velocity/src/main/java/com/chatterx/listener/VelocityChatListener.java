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

package com.chatterx.listener;

import com.chatterx.VelocityChatterX;
import com.chatterx.user.VelocityUser;
import com.velocitypowered.api.event.AwaitingEventExecutor;
import com.velocitypowered.api.event.EventManager;
import com.velocitypowered.api.event.EventTask;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.player.PlayerChatEvent;
import com.velocitypowered.api.proxy.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Listens to the chat event of Velocity after every plugin that can mute a player and before SignedVelocity.
 *
 * <p>It also asks the other plugins about a text when Velocity itself does not do it: for chat packets that are read
 * before it, and for shortcut commands. SignedVelocity must never see such a question. It turns a stopped message
 * into an allowed one and tells the backend server what to do with it, but no message of a question gets there: the
 * server would do that to the next one.</p>
 */
public class VelocityChatListener {

    private final VelocityChatterX plugin;
    private final Map<PlayerChatEvent, CompletableFuture<Optional<String>>> questions = new ConcurrentHashMap<>();
    @Nullable
    private volatile PlayerListener players;

    public VelocityChatListener(@NotNull VelocityChatterX plugin) {
        this.plugin = plugin;
    }

    /**
     * SignedVelocity has the lowest priority there is. This has the same, so it must be registered first.
     */
    public void register() {
        final EventManager events = plugin.getServer().getEventManager();
        try {
            events.register(plugin, PlayerChatEvent.class, Short.MIN_VALUE, (AwaitingEventExecutor<PlayerChatEvent>) event -> {
                final CompletableFuture<Optional<String>> answer = questions.remove(event);
                if (answer == null) {
                    onPlayerChat(event);
                    return null;
                }
                // The event is never resumed, so nobody else sees it
                return EventTask.withContinuation(ignored -> answer.complete(getText(event)));
            });
        } catch (NoSuchMethodError e) {
            // Velocity 3.2.0 does not have such priorities. There, questions are answered when the event ends
            events.register(plugin, PlayerChatEvent.class, PostOrder.LAST, event -> {
                if (!questions.containsKey(event)) {
                    onPlayerChat(event);
                }
            });
        }
    }

    /**
     * Handles what players say with the event, for when chat packets are not read
     */
    public void handleChat(@NotNull PlayerListener players) {
        this.players = players;
    }

    private void onPlayerChat(@NotNull PlayerChatEvent event) {
        final PlayerListener players = this.players;
        if (players != null) {
            getText(event)
                    .filter(text -> players.handlePlayerChat(VelocityUser.adapt(event.getPlayer(), plugin), text))
                    .ifPresent(text -> event.setResult(PlayerChatEvent.ChatResult.denied()));
        }
    }

    /**
     * Shows a text to the other plugins as something that the player says in the chat
     *
     * @return completes with the text to say, or empty if another plugin stopped it
     */
    @NotNull
    public CompletableFuture<Optional<String>> ask(@NotNull Player player, @NotNull String text) {
        final PlayerChatEvent event = new PlayerChatEvent(player, text);
        final CompletableFuture<Optional<String>> answer = new CompletableFuture<>();
        questions.put(event, answer);
        plugin.getServer().getEventManager().fire(event).whenComplete((ended, error) -> {
            questions.remove(event);
            answer.complete(getText(event));
        });
        return answer;
    }

    @NotNull
    private static Optional<String> getText(@NotNull PlayerChatEvent event) {
        return event.getResult().isAllowed()
                ? Optional.of(event.getResult().getMessage().orElse(event.getMessage())) : Optional.empty();
    }

}

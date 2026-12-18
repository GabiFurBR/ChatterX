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

package com.chatterx.event;

import com.chatterx.BukkitChatterX;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface BukkitEventProvider extends EventProvider {

    @Override
    default CompletableFuture<ChatMessageEvent> fireChatMessageEvent(@NotNull OnlineUser player,
                                                                    @NotNull String message,
                                                                    @NotNull String channelId) {
        final CompletableFuture<ChatMessageEvent> completableFuture = new CompletableFuture<>();
        final BukkitChatMessageEvent event = new BukkitChatMessageEvent(player, message, channelId);
        runOnServerThread(() -> {
            getPlugin().getServer().getPluginManager().callEvent(event);
            completableFuture.complete(event);
        });
        return completableFuture;
    }

    @Override
    default CompletableFuture<PrivateMessageEvent> firePrivateMessageEvent(@NotNull OnlineUser sender,
                                                                          @NotNull List<OnlineUser> receivers,
                                                                          @NotNull String message) {
        final CompletableFuture<PrivateMessageEvent> completableFuture = new CompletableFuture<>();
        final BukkitPrivateMessageEvent event = new BukkitPrivateMessageEvent(sender, receivers, message);
        runOnServerThread(() -> {
            getPlugin().getServer().getPluginManager().callEvent(event);
            completableFuture.complete(event);
        });
        return completableFuture;
    }

    @Override
    default CompletableFuture<BroadcastMessageEvent> fireBroadcastMessageEvent(@NotNull OnlineUser sender,
                                                                              @NotNull String message) {
        final CompletableFuture<BroadcastMessageEvent> completableFuture = new CompletableFuture<>();
        final BukkitBroadcastMessageEvent event = new BukkitBroadcastMessageEvent(sender, message);
        runOnServerThread(() -> {
            getPlugin().getServer().getPluginManager().callEvent(event);
            completableFuture.complete(event);
        });
        return completableFuture;
    }

    BukkitChatterX getPlugin();

    /**
     * Bukkit events must be fired from the server thread. Folia has no single server thread and refuses the
     * Bukkit scheduler, so its global region is used instead.
     */
    private void runOnServerThread(@NotNull Runnable task) {
        getPlugin().getMorePaperLib().scheduling().globalRegionalScheduler().run(task);
    }

}

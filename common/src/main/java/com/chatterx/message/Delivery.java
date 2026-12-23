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
import com.chatterx.user.OnlineUser;
import com.chatterx.user.UserCache.SpyColor;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;

/**
 * Everything to do when the turn of a message comes, in order. A problem in one step, or with one player, does not
 * stop the others.
 */
final class Delivery {

    private final ChatterX plugin;
    private final List<CompletableFuture<Runnable>> steps = new ArrayList<>();

    Delivery(@NotNull ChatterX plugin) {
        this.plugin = plugin;
    }

    @NotNull
    Delivery run(@NotNull Runnable step) {
        steps.add(CompletableFuture.completedFuture(step));
        return this;
    }

    /**
     * @param text read once, when its turn comes
     */
    @NotNull
    Delivery send(@NotNull Collection<? extends OnlineUser> people, @NotNull CompletableFuture<Supplier<Component>> text) {
        steps.add(text.thenApply(message -> () -> {
            final Component component = message.get();
            people.forEach(person -> attempt(() -> person.sendMessage(component)));
        }));
        return this;
    }

    /**
     * @param text the message for the spies who chose a color
     */
    @NotNull
    Delivery sendToSpies(@NotNull Map<OnlineUser, SpyColor> spies,
                         @NotNull Function<SpyColor, CompletableFuture<Supplier<Component>>> text) {
        for (SpyColor color : new HashSet<>(spies.values())) {
            send(spies.keySet().stream().filter(spy -> spies.get(spy) == color).toList(), text.apply(color));
        }
        return this;
    }

    @NotNull
    CompletableFuture<Runnable> ready() {
        return CompletableFuture.allOf(steps.toArray(CompletableFuture[]::new))
                .thenApply(done -> () -> steps.forEach(step -> attempt(step.join())));
    }

    private void attempt(@NotNull Runnable step) {
        try {
            step.run();
        } catch (Throwable e) {
            plugin.log(Level.WARNING, "A chat message could not be sent to everyone", e);
        }
    }

}

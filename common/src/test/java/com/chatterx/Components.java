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

package com.chatterx;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * What a player sees and can click in a message
 */
public final class Components {

    private Components() {
    }

    @NotNull
    public static String plain(@NotNull Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    /**
     * Every different click, insertion and hover, in order, such as {@code run_command=/op Bob} or
     * {@code hover oi}. MineDown breaks long hovers into lines, so the spaces of a hover are left out.
     */
    @NotNull
    public static List<String> actions(@NotNull Component component) {
        final List<String> actions = new ArrayList<>();
        if (component.clickEvent() != null) {
            actions.add(component.clickEvent().action() + "=" + value(component.clickEvent()));
        }
        if (component.insertion() != null) {
            actions.add("insertion " + component.insertion());
        }
        if (component.hoverEvent() != null && component.hoverEvent().value() instanceof Component hover) {
            actions.add("hover " + plain(hover).replaceAll("\\s", ""));
            actions(hover).stream().map("inside a hover: "::concat).forEach(actions::add);
        }
        component.children().forEach(child -> actions.addAll(actions(child)));
        return actions.stream().distinct().toList();
    }

    /**
     * The tests also run with the Adventure of other servers, and the one of Minecraft 26 does not have the old name
     */
    @NotNull
    @SuppressWarnings("deprecation")
    private static String value(@NotNull ClickEvent click) {
        try {
            return click.value();
        } catch (NoSuchMethodError e) {
            return ((ClickEvent.Payload.Text) click.payload()).value();
        }
    }

    /**
     * The part of the message with exactly this text, with the style that it has on the screen
     */
    @NotNull
    public static Component find(@NotNull Component component, @NotNull String text) {
        if (component instanceof TextComponent found && found.content().equals(text)) {
            return component;
        }
        for (Component child : component.children()) {
            try {
                return find(child.style(child.style().merge(component.style(),
                        Style.Merge.Strategy.IF_ABSENT_ON_TARGET)), text);
            } catch (NoSuchElementException e) {
                // It may be in the next one
            }
        }
        throw new NoSuchElementException("'" + text + "' in " + component);
    }

}

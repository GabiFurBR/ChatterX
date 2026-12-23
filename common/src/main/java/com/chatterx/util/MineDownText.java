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

package com.chatterx.util;

import de.themoep.minedown.adventure.MineDown;
import de.themoep.minedown.adventure.MineDownParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Puts text written by players and by other plugins inside the MineDown formats of the owner of the server
 */
public final class MineDownText {

    /**
     * Paper and Velocity bring their own Adventure, and MineDown needs the one of Minecraft 1.21.9 to make clicks.
     * The servers before that one get the MineDown that was made for theirs.
     */
    private static final boolean OLD_ADVENTURE = !makesClicks();
    /**
     * The signs that mean something in MineDown
     */
    private static final Pattern SIGN = Pattern.compile("[\\\\\\[\\]()=&#*_~?]");
    /**
     * Keeps MineDown from making a link of the dots of an address, and from reading braces, which hold the words of a
     * hover together. Unicode has this one for the inner use of programs: it is in no text, and it is taken out of the
     * finished message.
     */
    private static final String SEPARATOR = "\uFDD0";
    private static final TextReplacementConfig FINISH = TextReplacementConfig.builder()
            .matchLiteral(SEPARATOR).replacement("").build();
    private static final Pattern COLOR = Pattern.compile("(?i)&#(?:[0-9a-f]{6}|[0-9a-f]{3})&|[&§][0-9a-fk-or]");
    private static final Pattern FORBIDDEN = Pattern.compile("[\\x00-\\x09\\x0B-\\x1F\\x7F§]");
    private static final Pattern NOT_IN_ARGUMENTS = Pattern.compile("[\\x00-\\x1F\\x7F§()\\\\]");
    private static final Pattern WEB_ADDRESS = Pattern.compile("https?://\\S+");
    private static final Pattern HEX_OF_OTHER_PLUGINS = Pattern.compile("(?i)([&§])x((?:\\1[0-9a-f]){6})");

    private MineDownText() {
    }

    /**
     * Text that is shown exactly as it was written
     */
    @NotNull
    public static String escape(@NotNull String text) {
        return SIGN.matcher(FORBIDDEN.matcher(text).replaceAll("")).replaceAll("\\\\$0")
                .replace(".", "." + SEPARATOR).replace("{", SEPARATOR + "{").replace("}", "}" + SEPARATOR);
    }

    /**
     * Text that keeps its colors and styles, and nothing else: no clicks, hovers or links
     */
    @NotNull
    public static String colored(@NotNull String text) {
        final String hex = hex(text);
        final Matcher color = COLOR.matcher(hex);
        final StringBuilder colored = new StringBuilder();
        int end = 0;
        while (color.find()) {
            colored.append(escape(hex.substring(end, color.start()))).append(color.group());
            end = color.end();
        }
        return colored.append(escape(hex.substring(end))).toString();
    }

    /**
     * Text for a command or an address, as in {@code suggest_command=/msg Bob}. MineDown does not remove escapes
     * there, so the signs that could end the command or start another one are left out.
     */
    @NotNull
    public static String argument(@NotNull String text) {
        if (WEB_ADDRESS.matcher(text).matches()) {
            return NOT_IN_ARGUMENTS.matcher(text).replaceAll("");
        }
        return NOT_IN_ARGUMENTS.matcher(COLOR.matcher(hex(text)).replaceAll("")).replaceAll("").replace("=", "");
    }

    /**
     * Other plugins write {@code §x§f§f§0§0§a§a} for the color that MineDown calls {@code &#ff00aa&}
     */
    @NotNull
    public static String hex(@NotNull String text) {
        return HEX_OF_OTHER_PLUGINS.matcher(text)
                .replaceAll(color -> "&#" + color.group(2).replace(color.group(1), "") + "&");
    }

    /**
     * Reads a format. When MineDown cannot read it, or does not work with the Adventure of a future server, the text is
     * shown as it is instead of being lost.
     */
    @NotNull
    public static Component parse(@NotNull String text) {
        return parse(text, true);
    }

    /**
     * Reads the message of a player who can use colors and styles, but not clicks and hovers
     */
    @NotNull
    public static Component parseMessage(@NotNull String message) {
        return parse(message, false);
    }

    @NotNull
    private static Component parse(@NotNull String text, boolean clicks) {
        Component component;
        try {
            component = OLD_ADVENTURE ? readOnOldAdventure(text, clicks) : read(text, clicks);
        } catch (RuntimeException | LinkageError e) {
            component = Component.text(text);
        }
        return text.contains(SEPARATOR) ? component.replaceText(FINISH) : component;
    }

    @NotNull
    private static Component read(@NotNull String text, boolean clicks) {
        final MineDown mineDown = new MineDown(text);
        return (clicks ? mineDown : mineDown.disable(MineDownParser.Option.ADVANCED_FORMATTING)).toComponent();
    }

    @NotNull
    private static Component readOnOldAdventure(@NotNull String text, boolean clicks) {
        final com.chatterx.libraries.oldminedown.adventure.MineDown mineDown =
                new com.chatterx.libraries.oldminedown.adventure.MineDown(text);
        return (clicks ? mineDown : mineDown.disable(
                com.chatterx.libraries.oldminedown.adventure.MineDownParser.Option.ADVANCED_FORMATTING)).toComponent();
    }

    private static boolean makesClicks() {
        try {
            read("[a](suggest_command=/a)", true);
            return true;
        } catch (LinkageError e) {
            return false;
        }
    }

    /**
     * The color that a message after this format should have: the one that is active when the format ends or, if
     * there is none, the last one used in it
     */
    @Nullable
    public static TextColor lastColor(@NotNull String format) {
        Component last = parse(format + "|");
        TextColor color = last.color();
        for (List<Component> children = last.children(); !children.isEmpty(); children = last.children()) {
            last = children.get(children.size() - 1);
            color = last.color() != null ? last.color() : color;
        }
        return color != null ? color : lastColor(parse(format));
    }

    @Nullable
    private static TextColor lastColor(@NotNull Component component) {
        TextColor color = component.color();
        for (Component child : component.children()) {
            final TextColor childColor = lastColor(child);
            color = childColor != null ? childColor : color;
        }
        return color;
    }

}

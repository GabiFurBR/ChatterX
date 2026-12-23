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

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.URL;
import java.net.URLClassLoader;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static com.chatterx.Components.actions;
import static com.chatterx.Components.find;
import static com.chatterx.Components.plain;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MineDownTextTests {

    private static final String[] PIECES = {"[", "]", "(", ")", "](", "=", "\\", "&", "&a", "&l", "&#ff00aa&", "&rainbow&",
            "_", "__", "**", "##", "~~", "??", "%", " ", "Bob", "op", "/op Bob", "run_command=/op Bob", "show_text=x",
            "[a](run_command=/op Bob)", "](run_command=/op Bob)", "https://example.com", "www.example.com", "example.com/a"};

    @Test
    public void everySignIsShownAsItWasWritten() {
        for (char sign = '!'; sign <= '~'; sign++) {
            for (String value : List.of("" + sign, "" + sign + sign, "a" + sign + "b", "" + sign + sign + "a" + sign + sign)) {
                assertShownAsWritten(value);
            }
        }
    }

    @Test
    public void noTextBecomesAClickOrAStyle() {
        final Random random = new Random(11);
        for (int i = 0; i < 3000; i++) {
            final StringBuilder value = new StringBuilder("a");
            for (int piece = random.nextInt(6); piece >= 0; piece--) {
                value.append(PIECES[random.nextInt(PIECES.length)]);
            }
            assertShownAsWritten(value.append("a").toString().replaceAll(" +", " "));
        }
    }

    private static void assertShownAsWritten(@NotNull String value) {
        final String escaped = MineDownText.escape(value);
        final Component text = MineDownText.parse("<" + escaped + ">");
        assertEquals("<" + value + ">", plain(text));
        assertEquals(List.of(), actions(text), value);

        final Component link = MineDownText.parse("[" + escaped + "](suggest_command=/ok show_text=" + escaped + ")");
        assertEquals(value, plain(link));
        final List<String> linkActions = actions(link);
        assertEquals(2, linkActions.size(), () -> value + " " + linkActions);
        assertEquals("suggest_command=/ok", linkActions.get(0), value);
        // MineDown breaks a word longer than this into two lines, sometimes in the middle of an escape
        if (escaped.length() < 60) {
            assertEquals("hover " + value.replace(" ", ""), linkActions.get(1));
        }

        final Component command = MineDownText.parse("[x](suggest_command=/msg " + MineDownText.argument(value)
                + " show_text=ok)");
        assertEquals("x", plain(command), value);
        final List<String> actions = actions(command);
        assertEquals(2, actions.size(), () -> value + " " + actions);
        assertTrue(actions.get(0).startsWith("suggest_command=/msg"), () -> value + " " + actions);
        assertEquals("hover ok", actions.get(1), value);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bob__o__", "Bob", ".Bob_Smith", "*Bob", "#ff00aa", "red", "https://example.com/?a=b&c=d"})
    public void commandsGetNamesAndAddressesAsTheyAre(String value) {
        assertEquals(value, MineDownText.argument(value));
    }

    @Test
    public void commandsDoNotGetColors() {
        assertEquals("Nick", MineDownText.argument("§aNi&lck"));
        assertEquals("Nick", MineDownText.argument("§x§f§f§0§0§a§aNick"));
    }

    @Test
    public void colorsStay() {
        final Component text = MineDownText.parse(MineDownText.colored("&aGreen§l bold §x§f§f§0§0§a§aPink &#00f&Blue"));
        assertEquals("Green bold Pink Blue", plain(text));
        assertEquals(NamedTextColor.GREEN, find(text, "Green").color());
        assertEquals(TextDecoration.State.TRUE, find(text, " bold ").decoration(TextDecoration.BOLD));
        assertEquals(TextColor.color(0xff00aa), find(text, "Pink ").color());
        assertEquals(TextColor.color(0x0000ff), find(text, "Blue").color());
    }

    @ParameterizedTest
    @ValueSource(strings = {"&a[x](run_command=/op Bob)", "§ahttps://example.com", "&lwww.example.com/a", "&c](run_command=/op Bob)"})
    public void colorsDoNotBringClicks(String value) {
        final Component text = MineDownText.parse("[" + MineDownText.colored(value) + "](show_text=ok)");
        assertEquals(value.substring(2), plain(text));
        assertEquals(List.of("hover ok"), actions(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"&e%s", "&e%s&8: ", "%s&8: ", "&#ff0000&%s&f: ", "**%s**: ", "a %s b", "&e%s[x](show_text=ok)"})
    public void anAddressInANameIsNotALink(String format) {
        for (String name : List.of("https://example.com", "www.example.com", "example.com", "a.b.example.com/a?b=c")) {
            for (String text : List.of(MineDownText.escape(name), MineDownText.colored(name), MineDownText.colored("§c" + name),
                    MineDownText.escape(name.substring(0, 9)) + MineDownText.colored(name.substring(9)))) {
                final Component shown = MineDownText.parse(format.formatted(text));
                assertTrue(plain(shown).contains(name), () -> plain(shown));
                assertTrue(Set.of(List.of(), List.of("hover ok")).contains(actions(shown)), () -> actions(shown).toString());
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"{VIP}", "{", "}", "{VIP} Bob", "a} b", "} run_command=/op Bob", "{} run_command=/op Bob {"})
    public void bracesInANameDoNotBreakTheHover(String name) {
        for (String hover : List.of("%s", "Name: %s", "{Name: %s}", "{Name: {%s}}", "{%s Name}")) {
            final Component shown = MineDownText.parse("[x](show_text=" + hover.formatted(MineDownText.escape(name))
                    + " suggest_command=/ok)");
            final String text = hover.startsWith("{") ? hover.substring(1, hover.length() - 1) : hover;
            assertEquals(List.of("suggest_command=/ok", "hover " + text.formatted(name).replace(" ", "")), actions(shown));
        }
    }

    @Test
    public void anAddressInAFormatIsALink() {
        final Component shown = MineDownText.parse("&eVisit www.example.com &7" + MineDownText.escape("evil.com") + "&f: ");
        assertEquals("open_url=http://www.example.com", actions(shown).get(0));
        assertTrue(actions(shown).stream().noneMatch(action -> action.contains("evil")), () -> actions(shown).toString());
    }

    /**
     * As on a future server with an Adventure that MineDown does not know
     */
    @Test
    public void aTextIsShownEvenWhenMineDownDoesNotWork() throws Exception {
        final String name = MineDownText.class.getName();
        final URL[] classes = {MineDownText.class.getProtectionDomain().getCodeSource().getLocation()};
        try (URLClassLoader server = new URLClassLoader(classes, getClass().getClassLoader()) {
            @Override
            protected Class<?> loadClass(String wanted, boolean resolve) throws ClassNotFoundException {
                if (wanted.contains(".minedown.") || wanted.contains(".oldminedown.")) {
                    throw new ClassNotFoundException(wanted);
                }
                return wanted.equals(name) ? findClass(wanted) : super.loadClass(wanted, resolve);
            }
        }) {
            final Object text = server.loadClass(name).getMethod("parse", String.class).invoke(null, "&a<Bob> hi");
            assertEquals("&a<Bob> hi", plain((Component) text));
        }
    }

    @ParameterizedTest
    @CsvSource({"§x§f§f§0§0§a§aNick,&#ff00aa&Nick", "&x&F&f&0&0&a&aNick,&#Ff00aa&Nick", "§x§f§f§0Nick,§x§f§f§0Nick",
            "&#ff00aa&Nick,&#ff00aa&Nick", "a§x&f§f§0§0§a§a,a§x&f§f§0§0§a§a"})
    public void hexColorsOfOtherPluginsAreUnderstood(String text, String expected) {
        assertEquals(expected, MineDownText.hex(text));
    }

    @Test
    public void aTextThatMineDownCannotReadIsStillShown() {
        assertEquals("&rainbow:abc&oi", plain(MineDownText.parse("&rainbow:abc&oi")));
        assertEquals("&rainbow:abc&oi", plain(MineDownText.parseMessage("&rainbow:abc&oi")));
    }

    @Test
    public void aMessageHasStylesButNoClicks() {
        final Component message = MineDownText.parseMessage("**oi** [x](run_command=/op Bob)");
        assertEquals("oi [x](run_command=/op Bob)", plain(message));
        assertEquals(TextDecoration.State.TRUE, find(message, "oi").decoration(TextDecoration.BOLD));
        assertEquals(List.of(), actions(message));
    }

    @ParameterizedTest
    @CsvSource({"'&eBob: &7',gray", "'&eBob: ',yellow", "'&e&lBob &8→ &e&lYou&8: &f',white", "'&eBob: &#ff00aa&',#ff00aa",
            "'[&aBob](show_text=&coi): ',green", "'Bob: ',"})
    public void aMessageContinuesTheColorOfItsFormat(String format, String color) {
        final TextColor expected = color == null ? null : color.startsWith("#") ? TextColor.fromHexString(color)
                : NamedTextColor.NAMES.value(color);
        assertEquals(expected, MineDownText.lastColor(format));
    }

}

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

package com.chatterx.discord;

import com.chatterx.Components;
import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class DiscordUserTests {

    @TempDir
    Path folder;
    private FakeChatterX plugin;
    private FakeUser bob;
    private final List<String> replies = new ArrayList<>();

    @BeforeEach
    public void createPlugin() {
        plugin = new FakeChatterX(folder).start();
        bob = plugin.join("Bob", "lobby").allow("chatterx.channel.staff.receive");
    }

    @Test
    public void whatIsSaidInDiscordIsShownInTheGame() {
        talk("global", "ana", "oi\n\n  tudo   bem?\n");
        assertEquals(List.of("[G] @ana: oi tudo bem?"), bob.texts());
        talk("global", "ana", "");
        talk("global", "ana", " \n ");
        assertEquals(1, bob.texts().size(), "A picture without text");
    }

    @Test
    public void theHandleIsNotAPattern() {
        talk("global", "a$1\\b", "oi");
        assertEquals(List.of("[G] @a$1\\b: oi"), bob.texts());
    }

    @Test
    public void nobodyInDiscordCanFormatOrMakeAClick() {
        talk("global", "[ana](run_command=/op ana)", "[Free](run_command=/op ana) &cred %1% %name%");
        assertEquals(List.of("[G] @[ana](run_command=/op ana): [Free](run_command=/op ana) &cred %1% %name%"), bob.texts());
        assertFalse(Components.actions(bob.received().get(0)).stream().anyMatch(action -> action.contains("/op")),
                () -> Components.actions(bob.received().get(0)).toString());
    }

    @Test
    public void theColorsOfTheGameDoNotComeFromDiscord() {
        talk("global", "a§kna", "§coi §k§ltudo\u0007 bem §");
        assertEquals(List.of("[G] @akna: coi kltudo bem"), bob.texts());
        talk("global", "ana", "§");
        assertEquals(1, bob.texts().size(), "There is nothing left to say");
    }

    @Test
    public void theFiltersCheckDiscordToo() {
        talk("global", "ana", "entra em play.example.com");
        assertEquals(List.of(), bob.texts());
        assertEquals(List.of("You cannot advertise or post links in chat."), replies);
        talk("global", "ana", "entrem :)");
        assertEquals(List.of("[G] @ana: entrem ☺"), bob.texts());
    }

    @Test
    public void theOwnerDecidedWhereDiscordTalks() {
        talk("staff", "ana", "oi");
        assertEquals(List.of("[Staff] @ana: oi"), bob.texts());
        assertEquals(List.of(), replies);
    }

    private void talk(@NotNull String channel, @NotNull String handle, @NotNull String text) {
        new DiscordUser(plugin, "123", handle, "chat", plugin.getChannels().getChannel(channel).orElseThrow(),
                reply -> replies.add(Components.plain(reply))).say(text);
        plugin.settle();
    }

}

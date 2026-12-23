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

package com.chatterx.command;

import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class SpyCommandTests {

    private final Locale language = Locale.getDefault();
    @TempDir
    Path folder;
    private FakeChatterX plugin;
    private FakeUser alice;

    @BeforeEach
    public void startPlugin() {
        Locale.setDefault(Locale.forLanguageTag("tr-TR"));
        plugin = new FakeChatterX(folder).start();
        alice = plugin.join("Alice", "lobby");
        alice.operator = true;
    }

    @AfterEach
    public void restoreLanguage() {
        Locale.setDefault(language);
    }

    @Test
    public void colorsAreCompletedInAnyLanguageOfTheServer() {
        for (CommandBase command : List.of(new SocialSpyCommand(plugin), new LocalSpyCommand(plugin))) {
            assertEquals(16, command.suggest(alice, new String[]{""}).size());
            assertEquals(List.of("white"), command.suggest(alice, new String[]{"WHI"}));
            assertEquals(List.of("light_purple"), command.suggest(alice, new String[]{"li"}));
            assertEquals(List.of(), command.suggest(alice, new String[]{"red", ""}));
        }
    }

    @Test
    public void spyingIsTurnedOnAndOff() {
        new SocialSpyCommand(plugin).execute(alice, new String[]{"light_purple"});
        new LocalSpyCommand(plugin).execute(alice, new String[]{"white"});
        assertTrue(plugin.getUserCache().isSocialSpying(alice));
        assertTrue(plugin.getUserCache().isLocalSpying(alice));
        assertTrue(alice.texts().get(0).endsWith("light purple"), alice.texts()::toString);
        assertTrue(alice.texts().get(1).endsWith("white"), alice.texts()::toString);

        new SocialSpyCommand(plugin).execute(alice, new String[0]);
        new LocalSpyCommand(plugin).execute(alice, new String[0]);
        assertFalse(plugin.getUserCache().isSocialSpying(alice));
        assertFalse(plugin.getUserCache().isLocalSpying(alice));
    }

    @Test
    public void whoCanUseARenamedCommandKeepsSpying() {
        plugin.edit("config.yml", config -> config.replace("- /socialspy", "- /espiar").replace("- /localspy", "- /ouvir"))
                .start();
        final FakeUser bob = plugin.join("Bob", "lobby");
        final FakeUser carol = plugin.join("Carol", "lobby");
        final FakeUser spy = plugin.join("Spy", "survival").allow("chatterx.command.espiar", "chatterx.command.ouvir");
        new SocialSpyCommand(plugin).execute(spy, new String[0]);
        new LocalSpyCommand(plugin).execute(spy, new String[0]);
        spy.forget();

        new MessageCommand(plugin).execute(bob, new String[]{"Carol", "segredo"});
        new ShortcutCommand("/l", "local", plugin).execute(carol, new String[]{"aqui"});
        plugin.settle();
        assertEquals(List.of("[Spy] Bob → Carol: segredo", "[Spy] [local] Carol: aqui"), spy.texts());

        spy.deny("chatterx.command.espiar", "chatterx.command.ouvir");
        new MessageCommand(plugin).execute(bob, new String[]{"Carol", "outro"});
        plugin.settle();
        assertEquals(2, spy.texts().size(), "Who loses the permission stops spying");
        assertFalse(plugin.getUserCache().isSocialSpying(spy));
    }

}

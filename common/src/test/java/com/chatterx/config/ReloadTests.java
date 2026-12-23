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

package com.chatterx.config;

import com.chatterx.FakeChatterX;
import com.chatterx.FakeUser;
import com.chatterx.channel.Channel;
import com.chatterx.command.ChatterXCommand;
import com.chatterx.message.ChatMessage;
import com.chatterx.message.PrivateMessage;
import com.chatterx.user.UserCache;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ReloadTests {

    private static final String LINK = "olha www.example.com";

    @TempDir
    Path folder;
    private FakeChatterX plugin;
    private FakeUser alice;
    private FakeUser bob;

    @BeforeEach
    public void createPlugin() {
        plugin = new FakeChatterX(folder);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
            filters.yml  | enabled: true            | enabled true             | could not find expected ':'
            filters.yml  | max_caps_percentage: 0.4 | max_caps_percentage: oi  | 'oi' is not valid for max_caps_percentage
            channels.yml | broadcast_scope: GLOBAL  | broadcast_scope: MUNDO   | 'MUNDO' is not valid for broadcast_scope. Valid values are: [GLOBAL, LOCAL
            channels.yml | filtered: true           | filtered: sim            | 'sim' is not valid for filtered. It must be true or false
            channels.yml | restricted_servers: []   | restricted_servers: spawn | 'spawn' is not valid for restricted_servers. It must be a list
            channels.yml | channel_log_format       | default_channel          | found duplicate key default_channel
            config.yml   | max_size: 10             | max_size: dez            | 'dez' is not valid for max_size. It must be a number
            config.yml   | max_size: 10             | "max_size:\t10"          | cannot start any token
            """)
    public void aMistakeInAFileIsExplainedAndChangesNothing(String file, String good, String bad, String problem) {
        start();
        // All the files change, and one of them has a mistake
        plugin.edit("config.yml", config -> config.replace("%name% joined the network", "%name% chegou"));
        plugin.edit("channels.yml", channels -> channels.replace("&#00fb9a&[G]", "[Todos]"));
        plugin.edit("filters.yml", filters -> filters.replaceFirst("(?s)(ADVERTISING:.*?enabled: )true", "$1false"));
        final long line = plugin.read(file).split(Pattern.quote(good), 2)[0].chars().filter(c -> c == '\n').count() + 1;
        plugin.edit(file, yaml -> yaml.replaceFirst(Pattern.quote(good), bad.replace("\\t", "\t")));

        reload();

        final String answer = String.join("\n", alice.texts());
        assertTrue(answer.contains(file + ", line " + line + ": ") && answer.contains(problem), answer);
        assertEquals(1, warnings().size(), warnings()::toString);
        assertTrue(answer.endsWith(warnings().get(0).substring("WARNING ".length())), warnings()::toString);
        alice.forget();
        say("oi");
        say(LINK);
        assertEquals(List.of("[G] Alice: oi"), bob.texts());
        assertEquals("&e%name% joined the network", plugin.getSettings().getJoinAndQuitMessages().getJoin().getFormat());
    }

    @Test
    public void aMistakeWhenStartingIsOneLineInTheConsole() {
        start();
        plugin.edit("channels.yml", channels -> channels.replaceFirst("filtered: true", "filtered: sim"));
        final FakeChatterX next = new FakeChatterX(folder);
        assertFalse(next.load());
        assertEquals(1, next.logs.size(), next.logs::toString);
        assertTrue(next.logs.get(0).startsWith("SEVERE ChatterX did not start. channels.yml, line "), next.logs::toString);
        next.shutdown();

        plugin.edit("channels.yml", channels -> channels.replaceFirst("filtered: sim", "filtered: true"));
        assertTrue(new FakeChatterX(folder).load());
    }

    @Test
    public void everythingIsReadAgain() {
        start();
        plugin.edit("channels.yml", channels -> channels.replace("&#00fb9a&[G]", "[Todos]"));
        plugin.edit("filters.yml", filters -> filters.replaceFirst("(?s)(ADVERTISING:.*?enabled: )true", "$1false"));
        plugin.write("messages-en-gb.yml", "locales:\n  error_no_permission_send: 'Sem %1%'\n");

        reload();
        assertEquals(List.of("ChatterX | Reloaded config & message files."), alice.texts());
        alice.forget();

        say(LINK);
        assertEquals(List.of("[Todos] Alice: " + LINK), bob.texts());
        new ChatMessage(channel("staff"), bob, "oi", plugin).dispatch();
        assertEquals("Sem staff", bob.texts().get(1));
    }

    @Test
    public void conversationsAndChannelsAreKept() {
        start();
        alice.operator = true;
        plugin.editUserCache(cache -> cache.setPlayerChannel(alice.getUuid(), "staff"));
        new PrivateMessage(alice, List.of("Bob"), "oi", plugin).dispatch();
        plugin.settle();
        final List<UserCache.Contact> conversation = plugin.getUserCache().getConversation(bob.getUuid());
        assertEquals(1, conversation.size());

        reload();

        assertEquals(Optional.of("staff"), plugin.getUserCache().getPlayerChannel(alice.getUuid()));
        assertEquals(conversation, plugin.getUserCache().getConversation(bob.getUuid()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"config.yml", "channels.yml", "filters.yml", "messages-en-gb.yml"})
    public void anEmptyFileGetsTheDefaults(String file) {
        start();
        final String before = plugin.read(file);
        for (String empty : List.of("", "\n  \n", "# Nothing\n\n# here\n", "\uFEFF# Nothing\n")) {
            plugin.write(file, empty);
            assertEquals(before, new FakeChatterX(folder).start().read(file));
        }
    }

    /**
     * Some editors, such as the Notepad of older versions of Windows, put an invisible mark before the text
     */
    @Test
    public void filesWithAMarkBeforeTheTextWork() {
        start();
        plugin.editUserCache(cache -> cache.setPlayerChannel(alice.getUuid(), "staff"));
        plugin.shutdown();
        plugin.edit("channels.yml", channels -> "\uFEFF" + channels.replace("&#00fb9a&[G]", "[Todos]"));
        plugin.edit("filters.yml", filters -> "\uFEFF" + filters.replaceFirst("(?s)(ADVERTISING:.*?enabled: )true", "$1false"));
        plugin.edit("config.yml", config -> "\uFEFF" + config.replace("%name% joined the network", "%name% chegou"));
        plugin.edit("user_cache.yml", cache -> "\uFEFF" + cache);
        plugin.write("messages-en-gb.yml", "\uFEFFlocales:\n  error_no_permission_send: 'Sem %1%'\n");

        plugin = new FakeChatterX(folder);
        start();
        assertEquals(List.of(), warnings());
        assertEquals("&e%name% chegou", plugin.getSettings().getJoinAndQuitMessages().getJoin().getFormat());
        assertEquals(Optional.of("staff"), plugin.getUserCache().getPlayerChannel(alice.getUuid()));
        say(LINK);
        assertEquals(List.of("[Todos] Alice: " + LINK), bob.texts());
        new ChatMessage(channel("staff"), bob, "oi", plugin).dispatch();
        assertEquals("Sem staff", bob.texts().get(1));
    }

    @Test
    public void aFileThatIsNotInUtf8SaysSo() throws IOException {
        start();
        Files.write(plugin.getConfigDirectory().resolve("channels.yml"), plugin.read("channels.yml")
                .replace("[Staff]", "[Administração]").getBytes(StandardCharsets.ISO_8859_1));

        reload();
        assertTrue(alice.texts().get(0).contains("channels.yml: it must be saved as UTF-8"), alice.texts()::toString);
    }

    @Test
    public void aChannelNeedsAnId() {
        start();
        plugin.edit("channels.yml", channels -> channels.replaceFirst("- id: global", "- ide: global"));
        final FakeChatterX next = new FakeChatterX(folder);
        assertTrue(assertThrows(InvalidConfigException.class, next::start).getMessage()
                .startsWith("channels.yml: a channel has no id"));
    }

    @ParameterizedTest
    @CsvSource({"config.yml, msg_aliases", "config.yml, reply_aliases", "config.yml, socialspy_aliases",
            "config.yml, localspy_aliases", "config.yml, broadcast_aliases", "channels.yml, channel_command_aliases"})
    public void aCommandNeedsAName(String file, String option) {
        start();
        plugin.edit(file, yaml -> yaml.replaceFirst("( *)" + option + ":(\\R\\1- .*)+", "$1" + option + ": []"));
        final FakeChatterX next = new FakeChatterX(folder);
        assertEquals(file + ": " + option + " is empty. The command needs at least one name",
                assertThrows(InvalidConfigException.class, next::start).getMessage());
    }

    @Test
    public void aChannelWithoutOptionsWorks() {
        plugin.write("channels.yml", "default_channel: global\nchannels:\n- id: global\n");
        start();
        say("oi");
        assertEquals(List.of("<Alice> oi"), bob.texts());
        assertEquals(Channel.BroadcastScope.GLOBAL, channel("global").getBroadcastScope());
    }

    @Test
    public void defaultChannelsThatDoNotExistAreExplained() {
        plugin.write("channels.yml", """
                default_channel: geral
                server_default_channels:
                  spawn: espera
                  lobby: global
                channels:
                - id: global
                """);
        start();
        assertEquals(List.of("WARNING channels.yml: the default channel \"geral\" does not exist",
                "WARNING channels.yml: the default channel \"espera\" of the server \"spawn\" does not exist"), warnings());
    }

    @Test
    public void badServerPatternsAreExplainedOnce() {
        plugin.write("channels.yml", """
                server_default_channels:
                  '*vip': global
                channels:
                - id: global
                  restricted_servers: ['(lobby', 'pvp.*']
                """).write("config.yml", "message_command:\n  restricted_servers: ['[a']\n");
        start();
        alice.server = "(Lobby";
        say("oi");
        say("oi de novo");

        assertEquals(List.of(), bob.texts());
        assertEquals(3, warnings().size(), warnings()::toString);
        assertTrue(warnings().get(0).startsWith("WARNING config.yml: \"[a\" is not a pattern, so it is only the name"),
                warnings()::toString);
        assertTrue(warnings().get(1).contains("channels.yml: \"*vip\""), warnings()::toString);
        assertTrue(warnings().get(2).contains("channels.yml: \"(lobby\""), warnings()::toString);
    }

    @NotNull
    private List<String> warnings() {
        return plugin.logs.stream().filter(line -> !line.startsWith("INFO")).toList();
    }

    private void start() {
        plugin.start();
        alice = plugin.join("Alice", "lobby");
        bob = plugin.join("Bob", "lobby");
    }

    private void reload() {
        alice.operator = true;
        new ChatterXCommand(plugin).execute(alice, new String[]{"reload"});
        alice.operator = false;
    }

    private void say(@NotNull String text) {
        new ChatMessage(channel("global"), alice, text, plugin).dispatch();
        plugin.settle();
    }

    @NotNull
    private Channel channel(@NotNull String id) {
        return plugin.getChannels().getChannel(id).orElseThrow();
    }

}

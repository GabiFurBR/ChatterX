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

import com.chatterx.ChatterX;
import com.chatterx.channel.Channel;
import com.chatterx.util.ServerPattern;
import de.exlll.configlib.NameFormatters;
import de.exlll.configlib.YamlConfigurationProperties;
import de.exlll.configlib.YamlConfigurationStore;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Level;
import java.util.stream.Stream;

/**
 * Reads the files that the owner of the server writes, and explains what is wrong in them
 */
final class ConfigFiles {

    static final String SETTINGS = "config.yml";
    static final String CHANNELS = "channels.yml";
    static final String FILTERS = "filters.yml";
    // A message with nothing after the colon is one that the owner does not want, not one that is missing
    static final YamlConfigurationStore<Locales> LOCALES = new YamlConfigurationStore<>(Locales.class,
            getProperties(Locales.CONFIG_HEADER).inputNulls(true).build());

    private final ChatterX plugin;

    ConfigFiles(@NotNull ChatterX plugin) {
        this.plugin = plugin;
    }

    /**
     * Reads a file and adds the options that it does not have yet. If there is nothing in it, all of them are added.
     */
    @NotNull
    <T> T read(@NotNull String name, @NotNull Class<T> type, @NotNull String header) {
        final Path file = getPath(name);
        try {
            if (isEmpty(file)) {
                Files.deleteIfExists(file);
            }
            return new YamlConfigurationStore<>(type, getProperties(header).build()).update(file);
        } catch (IOException | RuntimeException e) {
            throw InvalidConfigException.of(file, e);
        }
    }

    /**
     * Reads the messages in a language. The owner may have written them, in part or in a language of their own: the
     * ones that are missing come from the plugin.
     */
    @NotNull
    Locales readLocales(@NotNull String language) {
        final String code = language.strip().toLowerCase(Locale.ROOT).replace('_', '-');
        final boolean known = Locales.LANGUAGES.contains(code);
        final Optional<Path> written = Stream.of(language.strip(), code)
                .flatMap(name -> findLocales(name).stream()).findFirst();
        if (!known && written.isEmpty()) {
            warn(SETTINGS, "there is no language \"" + language + "\", so the messages are in " + Locales.DEFAULT_LOCALE
                    + ". The languages are: " + String.join(", ", Locales.LANGUAGES));
            return readLocales(Locales.DEFAULT_LOCALE);
        }

        final Path file = written.orElseGet(() -> getPath("messages-" + code + ".yml"));
        final Locales builtIn = readBuiltInLocales(known ? code : Locales.DEFAULT_LOCALE);
        try {
            if (isEmpty(file)) {
                LOCALES.save(builtIn, file);
            }
            final Locales locales = LOCALES.load(file);
            locales.addMissing(builtIn);
            locales.addMissing(readBuiltInLocales(Locales.DEFAULT_LOCALE));
            return locales;
        } catch (IOException | RuntimeException e) {
            throw InvalidConfigException.of(file, e);
        }
    }

    @NotNull
    private Optional<Path> findLocales(@NotNull String language) {
        try {
            return Optional.of(getPath("messages-" + language + ".yml")).filter(Files::exists);
        } catch (InvalidPathException e) {
            // This system has no files with such a name
            return Optional.empty();
        }
    }

    @NotNull
    private Locales readBuiltInLocales(@NotNull String language) {
        try (InputStream input = plugin.getResource("locales/" + language + ".yml")) {
            return LOCALES.read(input);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read the messages of ChatterX in " + language, e);
        }
    }

    /**
     * Looks for what the files can have but does not make sense. What still works is only explained in the console.
     */
    void check(@NotNull Settings settings, @NotNull Channels channels) {
        final Set<String> ids = new HashSet<>();
        for (Channel channel : channels.getChannels()) {
            if (channel.getId() == null || channel.getId().isBlank()) {
                throw new InvalidConfigException(getPath(CHANNELS), "a channel has no id. Its format is \""
                        + channel.getFormat() + "\"");
            }
            if (!ids.add(channel.getId().toLowerCase(Locale.ROOT))) {
                warn(CHANNELS, "there is more than one channel with the id \"" + channel.getId()
                        + "\". Only the first one is used");
            }
        }

        if (channels.getChannel(channels.getDefaultChannel()).isEmpty()) {
            warn(CHANNELS, "the default channel \"" + channels.getDefaultChannel() + "\" does not exist");
        }
        channels.getServerDefaultChannels().forEach((server, channel) -> {
            if (channels.getChannel(channel).isEmpty()) {
                warn(CHANNELS, "the default channel \"" + channel + "\" of the server \"" + server + "\" does not exist");
            }
        });

        checkNames(SETTINGS, "msg_aliases", settings.getMessageCommand().getMsgAliases());
        checkNames(SETTINGS, "reply_aliases", settings.getMessageCommand().getReplyAliases());
        checkNames(SETTINGS, "socialspy_aliases", settings.getSocialSpy().getSocialspyAliases());
        checkNames(SETTINGS, "localspy_aliases", settings.getLocalSpy().getLocalspyAliases());
        checkNames(SETTINGS, "broadcast_aliases", settings.getBroadcastCommand().getBroadcastAliases());
        checkNames(CHANNELS, "channel_command_aliases", channels.getChannelCommandAliases());

        checkServers(SETTINGS, settings.getMessageCommand().getRestrictedServers());
        checkServers(CHANNELS, channels.getServerDefaultChannels().keySet());
        channels.getChannels().forEach(channel -> checkServers(CHANNELS, channel.getRestrictedServers()));
    }

    private void checkNames(@NotNull String file, @NotNull String option, @NotNull List<String> names) {
        if (names.isEmpty()) {
            throw new InvalidConfigException(getPath(file), option + " is empty. The command needs at least one name");
        }
    }

    private void checkServers(@NotNull String file, @NotNull Collection<String> patterns) {
        patterns.forEach(pattern -> ServerPattern.getProblem(pattern).ifPresent(problem -> warn(file, "\"" + pattern
                + "\" is not a pattern, so it is only the name of a server (" + problem + ")")));
    }

    private void warn(@NotNull String file, @NotNull String problem) {
        plugin.log(Level.WARNING, file + ": " + problem);
    }

    /**
     * @return whether the file does not exist or has nothing but comments
     */
    private static boolean isEmpty(@NotNull Path file) throws IOException {
        if (!Files.exists(file)) {
            return true;
        }
        // Some editors put an invisible mark before the text
        return Files.readAllLines(file).stream().map(line -> line.replace("\uFEFF", "").strip())
                .allMatch(line -> line.isEmpty() || line.startsWith("#"));
    }

    @NotNull
    private Path getPath(@NotNull String name) {
        return plugin.getConfigDirectory().resolve(name);
    }

    @NotNull
    private static YamlConfigurationProperties.Builder<?> getProperties(@NotNull String header) {
        return YamlConfigurationProperties.newBuilder()
                .charset(StandardCharsets.UTF_8)
                .setNameFormatter(NameFormatters.LOWER_UNDERSCORE)
                .header(header);
    }

}

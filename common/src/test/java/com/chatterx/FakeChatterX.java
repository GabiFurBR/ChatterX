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

import com.chatterx.config.Channels;
import com.chatterx.config.Filters;
import com.chatterx.config.Locales;
import com.chatterx.config.Settings;
import com.chatterx.discord.DiscordHook;
import com.chatterx.event.BroadcastMessageEvent;
import com.chatterx.event.ChatMessageEvent;
import com.chatterx.event.PrivateMessageEvent;
import com.chatterx.filter.ChatFilter;
import com.chatterx.getter.DataGetter;
import com.chatterx.getter.DefaultDataGetter;
import com.chatterx.message.ChatQueue;
import com.chatterx.placeholders.FormatFiller;
import com.chatterx.user.OnlineUser;
import com.chatterx.user.UserCache;
import com.chatterx.user.UserCacheStore;
import com.chatterx.util.Version;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.logging.Level;

/**
 * ChatterX without a server: the real configuration files, in a temporary folder, and fake players.
 */
public class FakeChatterX implements ChatterX {

    /**
     * Everything written to the console by the plugin, such as {@code WARNING Something happened}.
     */
    public final List<String> logs = new CopyOnWriteArrayList<>();
    /**
     * Every message sent to the console, as text.
     */
    public final List<String> console = new CopyOnWriteArrayList<>();
    /**
     * Placeholders of other plugins, by name, as PlaceholderAPI has them.
     */
    public final Map<String, Function<OnlineUser, String>> placeholders = new ConcurrentHashMap<>();
    private final FormatFiller formatFiller = new FormatFiller(this);
    private final ChatQueue chatQueue = new ChatQueue(this);
    public UserCacheStore userCacheStore = new UserCacheStore(this);
    /**
     * What other plugins do with the events.
     */
    public Consumer<ChatMessageEvent> onChat = event -> {
    };
    public Consumer<PrivateMessageEvent> onPrivateMessage = event -> {
    };
    public Consumer<BroadcastMessageEvent> onBroadcast = event -> {
    };
    public DataGetter dataGetter = new DefaultDataGetter();
    /**
     * What the other plugins of the platform do with a chat message: its text, or empty to stop it.
     */
    public Function<String, Optional<String>> otherPlugins = Optional::of;
    /**
     * Every chat message the other plugins were asked about, such as {@code Alice: hello}.
     */
    public final List<String> asked = new CopyOnWriteArrayList<>();

    private final Path directory;
    private final Map<UUID, FakeUser> online = Collections.synchronizedMap(new LinkedHashMap<>());
    private Settings settings;
    private Channels channels;
    private Filters filterSettings;
    private Locales locales;
    private UserCache.Editor userCache;
    private List<ChatFilter> filtersAndReplacers = List.of();
    private DiscordHook discordHook;

    public FakeChatterX(@NotNull Path temporaryFolder) {
        this.directory = temporaryFolder.resolve("plugins").resolve("ChatterX");
        this.formatFiller.setOtherPlugins((text, player) -> {
            for (Map.Entry<String, Function<OnlineUser, String>> placeholder : placeholders.entrySet()) {
                final String name = "%" + placeholder.getKey() + "%";
                text = text.contains(name) ? text.replace(name, placeholder.getValue().apply(player)) : text;
            }
            return CompletableFuture.completedFuture(text);
        });
    }

    /**
     * Writes a configuration file. Options left out get their default value when the plugin starts.
     */
    @NotNull
    public FakeChatterX write(@NotNull String file, @NotNull String yaml) {
        try {
            Files.createDirectories(directory);
            Files.writeString(directory.resolve(file), yaml);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return this;
    }

    /**
     * Changes a configuration file that already exists.
     */
    @NotNull
    public FakeChatterX edit(@NotNull String file, @NotNull UnaryOperator<String> change) {
        final String before = read(file);
        final String after = change.apply(before);
        if (after.equals(before)) {
            throw new IllegalArgumentException("Nothing changed in " + file + ":\n" + before);
        }
        return write(file, after);
    }

    @NotNull
    public String read(@NotNull String file) {
        try {
            return Files.readString(directory.resolve(file));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * Does what the plugin does when a server starts.
     */
    @NotNull
    public FakeChatterX start() {
        loadConfig();
        loadFilters();
        return this;
    }

    @NotNull
    public FakeUser join(@NotNull String name, @NotNull String server) {
        final FakeUser user = new FakeUser(name, server, this);
        online.put(user.getUuid(), user);
        return user;
    }

    public void quit(@NotNull FakeUser user) {
        online.remove(user.getUuid());
    }

    /**
     * Waits until every message sent so far has arrived.
     */
    public void settle() {
        chatQueue.flush(20_000);
    }

    @Override
    @NotNull
    public FormatFiller getFormatFiller() {
        return formatFiller;
    }

    @Override
    @NotNull
    public ChatQueue getChatQueue() {
        return chatQueue;
    }

    @Override
    @NotNull
    public UserCacheStore getUserCacheStore() {
        return userCacheStore;
    }

    @Override
    @NotNull
    public DataGetter getDataGetter() {
        return dataGetter;
    }

    @Override
    public Optional<DiscordHook> getDiscordHook() {
        return Optional.ofNullable(discordHook);
    }

    @Override
    public void setDiscordHook(@Nullable DiscordHook discordHook) {
        this.discordHook = discordHook;
    }

    @Override
    @NotNull
    public Version getVersion() {
        return Version.fromString("1.0.1");
    }

    @Override
    @NotNull
    public String getPluginDescription() {
        return "A fake ChatterX";
    }

    @Override
    @NotNull
    public String getPlatform() {
        return "Fake";
    }

    @Override
    public Optional<OnlineUser> getPlayer(@NotNull UUID uuid) {
        return Optional.ofNullable(online.get(uuid));
    }

    @Override
    @NotNull
    public Collection<OnlineUser> getOnlinePlayers() {
        synchronized (online) {
            return new ArrayList<>(online.values());
        }
    }

    @Override
    @NotNull
    public Collection<OnlineUser> getOnlinePlayersOnServer(@NotNull OnlineUser player) {
        return getOnlinePlayers().stream()
                .filter(user -> user.getServerName().equals(player.getServerName()))
                .toList();
    }

    @Override
    public boolean isPluginPresent(@NotNull String dependency) {
        return false;
    }

    @Override
    public void log(@NotNull Level level, @NotNull String message, @NotNull Throwable... throwable) {
        logs.add(level.getName() + " " + message + (throwable.length > 0 ? " " + throwable[0] : ""));
    }

    @Override
    @NotNull
    public Settings getSettings() {
        return settings;
    }

    @Override
    public void setSettings(@NotNull Settings settings) {
        this.settings = settings;
    }

    @Override
    @NotNull
    public Channels getChannels() {
        return channels;
    }

    @Override
    public void setChannels(@NotNull Channels channels) {
        this.channels = channels;
    }

    @Override
    @NotNull
    public Filters getFilterSettings() {
        return filterSettings;
    }

    @Override
    public void setFilterSettings(@NotNull Filters filterSettings) {
        this.filterSettings = filterSettings;
    }

    @Override
    @NotNull
    public Locales getLocales() {
        return locales;
    }

    @Override
    public void setLocales(@NotNull Locales locales) {
        this.locales = locales;
    }

    @Override
    @NotNull
    public UserCache getUserCache() {
        return userCache;
    }

    @Override
    public void setUserCache(@NotNull UserCache.Editor userCache) {
        this.userCache = userCache;
    }

    @Override
    @NotNull
    public List<ChatFilter> getFiltersAndReplacers() {
        return filtersAndReplacers;
    }

    @Override
    public void setFiltersAndReplacers(@NotNull List<ChatFilter> filtersAndReplacers) {
        this.filtersAndReplacers = filtersAndReplacers;
    }

    @Override
    public InputStream getResource(@NotNull String name) {
        return ChatterX.class.getClassLoader().getResourceAsStream(name);
    }

    @Override
    @NotNull
    public Path getConfigDirectory() {
        return directory;
    }

    @Override
    @NotNull
    public ChatterX getPlugin() {
        return this;
    }

    @Override
    @NotNull
    public Audience getAudience(@NotNull UUID user) {
        return Audience.empty();
    }

    @Override
    @NotNull
    @SuppressWarnings("UnstableApiUsage")
    public Audience getConsole() {
        return new Audience() {
            @Override
            public void sendMessage(@NotNull Component message) {
                console.add(PlainTextComponentSerializer.plainText().serialize(message));
            }
        };
    }

    @Override
    @NotNull
    public CompletableFuture<Optional<String>> askOtherPlugins(@NotNull OnlineUser player, @NotNull String text) {
        asked.add(player.getName() + ": " + text);
        return CompletableFuture.completedFuture(otherPlugins.apply(text));
    }

    @Override
    public CompletableFuture<ChatMessageEvent> fireChatMessageEvent(@NotNull OnlineUser player, @NotNull String message,
                                                                    @NotNull String channelId) {
        final FakeEvents.Chat event = new FakeEvents.Chat(player, message, channelId);
        onChat.accept(event);
        return CompletableFuture.completedFuture(event);
    }

    @Override
    public CompletableFuture<PrivateMessageEvent> firePrivateMessageEvent(@NotNull OnlineUser sender,
                                                                          @NotNull List<OnlineUser> receivers,
                                                                          @NotNull String message) {
        final FakeEvents.PrivateChat event = new FakeEvents.PrivateChat(sender, receivers, message);
        onPrivateMessage.accept(event);
        return CompletableFuture.completedFuture(event);
    }

    @Override
    public CompletableFuture<BroadcastMessageEvent> fireBroadcastMessageEvent(@NotNull OnlineUser sender,
                                                                              @NotNull String message) {
        final FakeEvents.Broadcast event = new FakeEvents.Broadcast(sender, message);
        onBroadcast.accept(event);
        return CompletableFuture.completedFuture(event);
    }

}

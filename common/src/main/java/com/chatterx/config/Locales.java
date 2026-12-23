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

import de.exlll.configlib.Configuration;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import net.kyori.adventure.text.Component;
import com.chatterx.ChatterX;
import com.chatterx.channel.Channel;
import com.chatterx.placeholders.FormatFiller;
import com.chatterx.placeholders.FormatFiller.People;
import com.chatterx.placeholders.FormatFiller.Value;
import com.chatterx.user.OnlineUser;
import com.chatterx.user.UserCache;
import com.chatterx.util.MineDownText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

@SuppressWarnings("FieldMayBeFinal")
@Getter
@Configuration
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class Locales {

    static final String CONFIG_HEADER = """
            ChatterX - Locales
            A maintained fork of HuskChat by William278
            See the plugin about menu (/chatterx about) for translation credits
            Formatted in MineDown: https://github.com/Phoenix616/MineDown
            Translate ChatterX: https://github.com/GabiFurBR/ChatterX/wiki/Translations""";

    private static final String FORMATTED_CHAT_PERMISSION = "chatterx.formatted_chat";
    static final String DEFAULT_LOCALE = "en-gb";
    static final List<String> LANGUAGES = List.of("bg-bg", "de-de", DEFAULT_LOCALE, "es-mx", "fr-fr", "hu-hu", "id-id",
            "it-it", "pt-br", "ru-ru", "zh-cn", "zh-tw");

    // The raw set of locales loaded from yaml
    Map<String, String> locales = new TreeMap<>();

    @Nullable
    public String getRawLocale(@NotNull String id) {
        return locales.get(id);
    }

    /**
     * Adds the messages that are not in this file. One that is there but was left empty stays empty.
     */
    void addMissing(@NotNull Locales other) {
        if (locales == null) {
            locales = new TreeMap<>();
        }
        locales.replaceAll((id, text) -> text == null ? "" : text);
        other.locales.forEach(locales::putIfAbsent);
    }

    /**
     * Sends a message of the language file to a player. A message left empty by the owner is not sent.
     *
     * @param replacements the values of {@code %1%}, {@code %2%} and so on. They can have colors.
     */
    public void sendMessage(@NotNull OnlineUser player, @NotNull String id, @NotNull String... replacements) {
        final String locale = getRawLocale(id);
        if (locale == null || locale.isBlank()) {
            return;
        }
        final Map<String, Value> values = new HashMap<>();
        for (String replacement : replacements) {
            values.put(String.valueOf(values.size() + 1), Value.colored(replacement));
        }
        player.sendMessage(MineDownText.parse(FormatFiller.insert(locale, values)));
    }

    @NotNull
    public CompletableFuture<Supplier<Component>> getChannelMessage(@NotNull OnlineUser sender, @NotNull Channel channel,
                                                                    @NotNull String message, @NotNull ChatterX plugin) {
        return fill(channel.getFormat(), People.of(sender), Map.of(), plugin)
                .thenApply(addMessage(message, canFormat(sender)));
    }

    /**
     * What the sender of a private message sees
     */
    @NotNull
    public CompletableFuture<Supplier<Component>> getOutboundMessage(@NotNull OnlineUser sender,
                                                                     @NotNull List<OnlineUser> recipients,
                                                                     @NotNull String message, @NotNull ChatterX plugin) {
        final Settings.MessageSettings.MessageFormat format = plugin.getSettings().getMessageCommand().getFormat();
        final OnlineUser first = recipients.get(0);
        return fill(recipients.size() == 1 ? format.getOutbound() : format.getGroupOutbound(),
                new People(first, sender, first), getGroupValues(recipients), plugin)
                .thenApply(addMessage(message, canFormat(sender)));
    }

    /**
     * What the recipients of a private message see
     */
    @NotNull
    public CompletableFuture<Supplier<Component>> getInboundMessage(@NotNull OnlineUser sender,
                                                                    @NotNull List<OnlineUser> recipients,
                                                                    @NotNull String message, @NotNull ChatterX plugin) {
        final Settings.MessageSettings.MessageFormat format = plugin.getSettings().getMessageCommand().getFormat();
        return fill(recipients.size() == 1 ? format.getInbound() : format.getGroupInbound(),
                new People(sender, sender, recipients.get(0)), getGroupValues(recipients), plugin)
                .thenApply(addMessage(message, canFormat(sender)));
    }

    /**
     * What a local spy sees: the message as it was written, without its colors
     */
    @NotNull
    public CompletableFuture<Supplier<Component>> getLocalSpyMessage(@NotNull UserCache.SpyColor color,
                                                                     @NotNull OnlineUser sender, @NotNull Channel channel,
                                                                     @NotNull String message, @NotNull ChatterX plugin) {
        return fill(plugin.getSettings().getLocalSpy().getFormat(), People.of(sender), Map.of(
                "spy_color", Value.format(color.colorCode), "channel", Value.text(channel.getId())), plugin)
                .thenApply(addMessage(message, false));
    }

    /**
     * What a social spy sees: the message as it was written, without its colors
     */
    @NotNull
    public CompletableFuture<Supplier<Component>> getSocialSpyMessage(@NotNull UserCache.SpyColor color,
                                                                      @NotNull OnlineUser sender,
                                                                      @NotNull List<OnlineUser> recipients,
                                                                      @NotNull String message, @NotNull ChatterX plugin) {
        final Settings.SocialSpySettings settings = plugin.getSettings().getSocialSpy();
        final Map<String, Value> values = getGroupValues(recipients);
        values.put("spy_color", Value.format(color.colorCode));
        return fill(recipients.size() == 1 ? settings.getFormat() : settings.getGroupFormat(),
                new People(sender, sender, recipients.get(0)), values, plugin)
                .thenApply(addMessage(message, false));
    }

    @NotNull
    public CompletableFuture<Supplier<Component>> getBroadcastMessage(@NotNull String message, @NotNull ChatterX plugin) {
        return CompletableFuture.completedFuture(plugin.getSettings().getBroadcastCommand().getFormat())
                .thenApply(addMessage(message, true));
    }

    /**
     * That a player joined or left
     */
    @NotNull
    public CompletableFuture<Supplier<Component>> getConnectionMessage(@NotNull OnlineUser player, @NotNull String format,
                                                                       @NotNull ChatterX plugin) {
        return fill(format, People.of(player), Map.of(), plugin).thenApply(text -> () -> MineDownText.parse(text));
    }

    @NotNull
    private static CompletableFuture<String> fill(@NotNull String format, @NotNull People people,
                                                  @NotNull Map<String, Value> values, @NotNull ChatterX plugin) {
        return plugin.getFormatFiller().fill(format, people, values);
    }

    private static boolean canFormat(@NotNull OnlineUser sender) {
        return sender.hasPermission(FORMATTED_CHAT_PERMISSION, false);
    }

    /**
     * Puts the message of a player after a format, in the color that the format ends with
     *
     * @param formatted whether the colors and styles in the message work
     */
    @NotNull
    private static Function<String, Supplier<Component>> addMessage(@NotNull String message, boolean formatted) {
        return format -> () -> Component.text()
                .append(MineDownText.parse(format))
                .append((formatted ? MineDownText.parseMessage(message) : Component.text(message))
                        .colorIfAbsent(MineDownText.lastColor(format)))
                .build();
    }

    @NotNull
    private static Map<String, Value> getGroupValues(@NotNull List<OnlineUser> recipients) {
        final List<String> names = recipients.stream().map(OnlineUser::getName).toList();
        final String others = Integer.toString(recipients.size() - 1);
        return new HashMap<>(Map.of(
                "group_amount", Value.text(others),
                "group_amount_subscript", Value.text(getSubscript(others)),
                "group_members", Value.text(String.join("\n", names)),
                "group_members_comma_separated", Value.text(String.join(",", names))));
    }

    // Get the corresponding subscript unicode characters from normal ones
    @NotNull
    private static String getSubscript(@NotNull String digits) {
        return digits.chars().mapToObj(digit -> String.valueOf((char) ('₀' + digit - '0'))).collect(Collectors.joining());
    }

}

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

import com.chatterx.ChatterX;
import com.chatterx.config.Settings;
import com.chatterx.message.ChatMessage;
import dev.vankka.mcdiscordreserializer.discord.DiscordSerializer;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.utils.MarkdownSanitizer;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.spicord.Spicord;
import org.spicord.api.addon.SimpleAddon;
import org.spicord.bot.DiscordBot;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Connects channels of the game to channels of Discord, both ways, through a bot of Spicord
 */
public class SpicordHook implements DiscordHook {

    private final ChatterX plugin;
    private final Addon addon;
    /**
     * The problems that the console already has
     */
    private final Set<String> explained = ConcurrentHashMap.newKeySet();

    public SpicordHook(@NotNull ChatterX plugin) {
        this.plugin = plugin;
        this.addon = new Addon();
        if (Spicord.getInstance().getAddonManager().registerAddon(addon)) {
            plugin.log(Level.INFO, "Registered ChatterX Spicord addon");
        } else {
            plugin.log(Level.SEVERE, "Unable to register ChatterX Spicord addon");
        }
    }

    @Override
    public void close() {
        if (!Spicord.isLoaded()) {
            return;
        }
        // Spicord does not tell the bots that an addon is gone
        final DiscordBot bot = addon.bot;
        if (bot != null) {
            bot.unloadAddon(addon);
        }
        Spicord.getInstance().getAddonManager().unregisterAddon(addon);
    }

    @Override
    public void postMessage(@NotNull ChatMessage message) {
        if (message.getSender() instanceof DiscordUser) {
            return;
        }
        final String channel = message.getChannel().getId();
        find(getSettings().getSpicord().getReceiveChannelMap(), channel)
                .flatMap(id -> findDiscordChannel(id, channel))
                .ifPresent(target -> send(message, target));
    }

    @NotNull
    private Optional<GuildMessageChannel> findDiscordChannel(@NotNull String id, @NotNull String channel) {
        final DiscordBot bot = addon.bot;
        if (bot == null || bot.getJda() == null) {
            return explain("No active bots found to dispatch message! Have you added \"chatterx\" to the \"addons:\" "
                    + "section of a bot in your Spicord config?");
        }
        final String name = "the Discord channel \"" + id + "\" (of the channel \"" + channel + "\")";
        final GuildChannel found;
        try {
            found = bot.getJda().getGuildChannelById(Long.parseLong(id.trim()));
        } catch (NumberFormatException e) {
            return explain("config.yml: " + name + " is not a channel ID, which has only numbers");
        }
        if (!(found instanceof GuildMessageChannel target)) {
            return explain("config.yml: " + name + " was not found by the bot");
        }
        return target.canTalk() ? Optional.of(target) : explain("The bot has no permission to talk in " + name);
    }

    private void send(@NotNull ChatMessage message, @NotNull GuildMessageChannel channel) {
        final String name = message.getSender().getName();
        final MessageCreateBuilder builder = new MessageCreateBuilder().setAllowedMentions(List.of());
        if (getSettings().getFormatStyle() == Format.EMBEDDED) {
            builder.setEmbeds(new EmbedBuilder()
                    .setDescription(message.getMessage())
                    .setColor(0x00fb9a)
                    .setFooter(name + " • " + message.getSender().getServerName(),
                            "https://minotar.net/avatar/" + message.getSender().getUuid() + "/64")
                    .setTimestamp(OffsetDateTime.now())
                    .build());
        } else {
            builder.setContent("### " + MarkdownSanitizer.escape(name) + "\n" + message.getMessage());
        }
        channel.sendMessage(builder.build()).queue(null, error -> explain("Discord refused a message of the channel \""
                + message.getChannel().getId() + "\": " + error.getMessage()));
    }

    private void receive(@NotNull MessageReceivedEvent event) {
        // Messages from bots include our own
        if (!event.isFromGuild() || event.getAuthor().isBot() || event.isWebhookMessage()) {
            return;
        }
        final Message message = event.getMessage();
        find(getSettings().getSpicord().getSendChannelMap(), event.getChannel().getId())
                .flatMap(plugin.getChannels()::getChannel)
                .ifPresent(channel -> new DiscordUser(plugin, event.getAuthor().getId(), getHandle(event.getAuthor()),
                        event.getChannel().getName(), channel, reply -> reply(message, reply))
                        .say(message.getContentDisplay()));
    }

    private void reply(@NotNull Message message, @NotNull Component text) {
        try {
            message.reply(DiscordSerializer.INSTANCE.serialize(text)).queue(null, error -> explain(
                    "Could not answer somebody in Discord: " + error.getMessage()));
        } catch (RuntimeException e) {
            explain("Could not answer somebody in Discord: " + e.getMessage());
        }
    }

    /**
     * @return the name, with the number that old accounts still have, such as {@code ana#0042}
     */
    @NotNull
    private static String getHandle(@NotNull User user) {
        final String number = user.getDiscriminator();
        return number.matches("0*") ? user.getName() : user.getName() + "#" + number;
    }

    @NotNull
    private static Optional<String> find(@NotNull Map<String, String> channels, @NotNull String id) {
        return channels.entrySet().stream().filter(entry -> entry.getKey().trim().equalsIgnoreCase(id))
                .map(Map.Entry::getValue).findFirst();
    }

    @NotNull
    private <T> Optional<T> explain(@NotNull String problem) {
        if (explained.add(problem)) {
            plugin.log(Level.WARNING, problem);
        }
        return Optional.empty();
    }

    @NotNull
    private Settings.DiscordSettings getSettings() {
        return plugin.getSettings().getDiscord();
    }

    private final class Addon extends SimpleAddon {

        private volatile DiscordBot bot;

        private Addon() {
            super("ChatterX", "chatterx", "ChatterX contributors (fork of HuskChat by William278)",
                    plugin.getVersion().toString());
        }

        @Override
        public void onLoad(DiscordBot bot) {
            this.bot = bot;
            plugin.log(Level.INFO, "Loaded ChatterX Spicord addon");
        }

        @Override
        public void onMessageReceived(@NotNull DiscordBot bot, @NotNull MessageReceivedEvent event) {
            receive(event);
        }

        @Override
        public void onShutdown(@NotNull DiscordBot bot) {
            plugin.log(Level.INFO, "Shutting down ChatterX Spicord addon...");
        }

    }

}

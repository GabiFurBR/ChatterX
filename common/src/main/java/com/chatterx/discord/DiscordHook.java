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
import com.chatterx.message.ChatMessage;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;

public interface DiscordHook {

    void postMessage(@NotNull ChatMessage message);

    /**
     * Another one takes its place, or the plugin is about to stop
     */
    default void close() {
    }

    /**
     * @return the chat message as Discord webhooks want it, in the style that the owner chose
     */
    @NotNull
    static String getDiscordMessageJson(@NotNull ChatterX plugin, @NotNull ChatMessage message) {
        final Format format = plugin.getSettings().getDiscord().getFormatStyle();
        final String channel = message.getChannel().getId();
        final String name = message.getSender().getName();
        // The text of the message is the last one, so that nothing is replaced in it
        return format.getPostMessageFormat(plugin)
                .replace("{SENDER_UUID}", message.getSender().getUuid().toString())
                .replace("{CURRENT_TIMESTAMP}", Instant.now().toString())
                .replace("{SENDER_CHANNEL}", escape(format == Format.INLINE ? toWebhookName(channel) : channel))
                .replace("{SENDER_USERNAME}", escape(format == Format.INLINE ? toWebhookName(name) : name))
                .replace("{CHAT_MESSAGE}", escape(message.getMessage()));
    }

    /**
     * Discord refuses messages from webhooks that have one of these words in their name
     */
    @NotNull
    private static String toWebhookName(@NotNull String name) {
        return name.replaceAll("(?i)(d)i(scord)", "$1*$2").replaceAll("(?i)(cly)d(e)", "$1*$2");
    }

    /**
     * @return the text as it is written inside the quotes of JSON
     */
    @NotNull
    private static String escape(@NotNull String text) {
        final StringBuilder escaped = new StringBuilder();
        for (char character : text.toCharArray()) {
            if (character < ' ') {
                escaped.append(String.format("\\u%04x", (int) character));
            } else {
                escaped.append(character == '"' || character == '\\' ? "\\" : "").append(character);
            }
        }
        return escaped.toString();
    }

    /**
     * Message format definitions for Discord webhooks
     */
    enum Format {

        EMBEDDED,
        INLINE;

        private volatile String format;

        @NotNull
        private String getPostMessageFormat(@NotNull ChatterX plugin) {
            if (this.format != null) {
                return this.format;
            }
            try (InputStream file = plugin.getResource("discord/" + name().toLowerCase(Locale.ENGLISH) + "_message.json")) {
                return this.format = new String(file.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException("Unable to load \"" + name() + "\" Discord message format", e);
            }
        }

    }

}

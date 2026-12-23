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
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * Sends the chat to Discord through webhooks. The address of a webhook is a secret, so it never goes to the console.
 */
public class WebHook implements DiscordHook {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final int ATTEMPTS = 3;
    private static final int MAX_WAITING = 100;
    private static final int TOO_MANY_REQUESTS = 429;
    private static final Set<Integer> DELETED = Set.of(401, 403, 404);

    private final ChatterX plugin;
    private final long retryMillis;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final Map<String, Target> targets = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

    public WebHook(@NotNull ChatterX plugin) {
        this(plugin, 2000);
    }

    WebHook(@NotNull ChatterX plugin, long retryMillis) {
        this.plugin = plugin;
        this.retryMillis = retryMillis;
        final Map<URI, Target> webhooks = new HashMap<>();
        plugin.getSettings().getDiscord().getChannelWebhooks().forEach((channel, text) -> findAddress(text).ifPresentOrElse(
                address -> targets.put(channel, webhooks.computeIfAbsent(address, webhook -> new Target(channel, webhook))),
                () -> plugin.log(Level.WARNING, "config.yml: the Discord webhook of the channel \"" + channel
                        + "\" is not a web address")));
    }

    @NotNull
    private static Optional<URI> findAddress(@NotNull String text) {
        try {
            final URI address = new URI(text.strip());
            return Optional.of(address).filter(uri -> uri.getHost() != null
                    && ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())));
        } catch (URISyntaxException e) {
            // The error has the address in it
            return Optional.empty();
        }
    }

    @Override
    public void postMessage(@NotNull ChatMessage message) {
        final Target target = targets.get(message.getChannel().getId());
        if (target != null) {
            target.post(DiscordHook.getDiscordMessageJson(plugin, message));
        }
    }

    /**
     * One webhook. It gets a message at a time, in order, as fast as Discord lets it.
     */
    private final class Target {

        private final String channel;
        private final URI address;
        private final ThreadPoolExecutor thread;
        /**
         * The problems that the console already has, by the answer of Discord (0 is no answer)
         */
        private final Set<Integer> explained = ConcurrentHashMap.newKeySet();
        private volatile boolean deleted;

        private Target(@NotNull String channel, @NotNull URI address) {
            this.channel = channel;
            this.address = address;
            // What was said long ago is worth less than what is being said
            final RejectedExecutionHandler dropOldest = (message, executor) -> {
                explain(TOO_MANY_REQUESTS, "There are more messages in the channel \"" + channel + "\" than Discord "
                        + "accepts from a webhook, so some of them are not sent there");
                executor.getQueue().poll();
                executor.execute(message);
            };
            this.thread = new ThreadPoolExecutor(1, 1, 30, TimeUnit.SECONDS, new LinkedBlockingQueue<>(MAX_WAITING), task -> {
                final Thread thread = new Thread(task, "ChatterX Discord");
                thread.setDaemon(true);
                return thread;
            }, dropOldest);
            this.thread.allowCoreThreadTimeOut(true);
        }

        private void post(@NotNull String json) {
            if (!deleted) {
                thread.execute(() -> send(json));
            }
        }

        private void send(@NotNull String json) {
            final HttpRequest request = HttpRequest.newBuilder(address)
                    .timeout(TIMEOUT)
                    .header("Content-Type", "application/json")
                    .header("User-Agent", "DiscordBot (https://github.com/GabiFurBR/ChatterX, " + plugin.getVersion() + ")")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            try {
                String problem = "";
                for (int attempt = 0; attempt < ATTEMPTS && !deleted; ) {
                    try {
                        final HttpResponse<String> response = client.send(request,
                                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                        final int answer = response.statusCode();
                        if (answer == TOO_MANY_REQUESTS) {
                            Thread.sleep(getWait(response));
                            continue;
                        }
                        if (answer < 500) {
                            handleAnswer(answer, response.body());
                            return;
                        }
                        problem = "it answered " + answer;
                    } catch (IOException e) {
                        problem = e.toString();
                    }
                    attempt++;
                    Thread.sleep(attempt < ATTEMPTS ? retryMillis : 0);
                }
                explain(0, "Could not reach Discord, so messages of the channel \"" + channel + "\" were not sent there: "
                        + problem);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        private void handleAnswer(int answer, @NotNull String reason) {
            if (answer / 100 == 2) {
                explained.remove(0);
            } else if (DELETED.contains(answer)) {
                deleted = true;
                explain(answer, "The Discord webhook of the channel \"" + channel + "\" does not exist anymore (Discord "
                        + "answered " + answer + "), so it is not used. Create another one, put it in config.yml and "
                        + "use /chatterx reload");
            } else {
                explain(answer, "Discord refused a message of the channel \"" + channel + "\". It answered " + answer
                        + ": " + reason.substring(0, Math.min(reason.length(), 200)));
            }
        }

        private void explain(int answer, @NotNull String problem) {
            if (explained.add(answer)) {
                plugin.log(Level.WARNING, problem);
            }
        }

    }

    /**
     * @return how long Discord asked to wait, in milliseconds
     */
    private static long getWait(@NotNull HttpResponse<?> response) {
        try {
            final double seconds = Double.parseDouble(response.headers().firstValue("Retry-After").orElse("1"));
            return (long) (Math.max(0, Math.min(seconds, 300)) * 1000);
        } catch (NumberFormatException e) {
            return 1000;
        }
    }

}

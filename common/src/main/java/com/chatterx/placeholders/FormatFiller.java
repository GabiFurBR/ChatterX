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

package com.chatterx.placeholders;

import com.chatterx.ChatterX;
import com.chatterx.user.OnlineUser;
import com.chatterx.util.MineDownText;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Puts the values of the placeholders in the formats of the owner. Each value is treated by who wrote it: the owner
 * can use all of MineDown, other plugins can use colors, and the names of the players are only text.
 */
public class FormatFiller {

    /**
     * Such as {@code %name%} or {@code %vault_eco balance%}. As in PlaceholderAPI, there can only be spaces after
     * the first underscore.
     */
    private static final Pattern PLACEHOLDER = Pattern.compile("%([\\p{L}\\p{N}][^%\\s_]*(?:_[^%]*)?)%");
    private static final Pattern SETTING = Pattern.compile("(?:^|\\s)([a-z_]+)=");
    private static final Set<String> SETTINGS_WITH_TEXT = Set.of("show_text", "hover");
    private static final String SENDER = "sender_";
    private static final String RECEIVER = "receiver_";
    private static final long PATIENCE_MILLIS = 3000;
    private static final int THREADS = 8;

    private final ChatterX plugin;
    private final long patience;
    // Not the threads that all plugins share: others can keep them busy, and small machines only have one
    private final Executor threads = createThreads();
    private final Set<String> explained = ConcurrentHashMap.newKeySet();
    private volatile PlaceholderReplacer otherPlugins;

    public FormatFiller(@NotNull ChatterX plugin) {
        this(plugin, PATIENCE_MILLIS);
    }

    FormatFiller(@NotNull ChatterX plugin, long patience) {
        this.plugin = plugin;
        this.patience = patience;
    }

    /**
     * Where to look for the placeholders that ChatterX does not have
     */
    public void setOtherPlugins(@NotNull PlaceholderReplacer otherPlugins) {
        this.otherPlugins = otherPlugins;
    }

    /**
     * Fills a format. The placeholders of ChatterX are read now. The ones of other plugins are read in another thread
     * and are left empty if they fail or take too long: the message is never lost.
     *
     * @param people who the placeholders are about
     * @param values other placeholders of this format, by name
     * @return the format, ready for MineDown
     */
    @NotNull
    public CompletableFuture<String> fill(@NotNull String format, @NotNull People people,
                                          @NotNull Map<String, Value> values) {
        final String text = MineDownText.hex(insertFormats(format, people));
        final Map<String, Value> found = new ConcurrentHashMap<>(values);
        final Set<String> unknown = new LinkedHashSet<>();
        replace(text, (name, position) -> {
            if (!found.containsKey(name) && !unknown.contains(name)) {
                final Optional<Value> value = getValue(name, people);
                value.ifPresentOrElse(present -> found.put(name, present), () -> unknown.add(name));
            }
            return found.containsKey(name) ? "" : null;
        });
        return askOtherPlugins(unknown, people, found).thenApply(done -> insert(text, found));
    }

    /**
     * Puts values in a text that has no other placeholders. The ones that are not in {@code values} stay as they are.
     */
    @NotNull
    public static String insert(@NotNull String text, @NotNull Map<String, Value> values) {
        return replace(text, (name, position) -> {
            final Value value = values.get(name);
            return value == null ? null : isArgument(text, position) ? value.argument() : value.text();
        });
    }

    /**
     * Prefixes and the like are formats too, so they go in first, and then their placeholders are filled with the rest
     */
    @NotNull
    private String insertFormats(@NotNull String format, @NotNull People people) {
        return replace(format, (name, position) -> Placeholder.find(withoutPerson(name))
                .filter(Placeholder::isFormat)
                .flatMap(placeholder -> getValue(name, people))
                .map(value -> replace(value.text(), (inside, at) -> "%" + personOf(name) + inside + "%"))
                .orElse(null));
    }

    /**
     * @return the value of a placeholder of ChatterX, or empty if it is not one of them
     */
    @NotNull
    private Optional<Value> getValue(@NotNull String name, @NotNull People people) {
        final OnlineUser person = people.about(name);
        return Placeholder.find(withoutPerson(name)).filter(placeholder -> person != null).map(placeholder -> {
            try {
                final String value = placeholder.getValue(plugin, person);
                return placeholder.isFormat() ? Value.format(value) : Value.text(value);
            } catch (Throwable e) {
                explain(name, "failed", e);
                return Value.EMPTY;
            }
        });
    }

    @NotNull
    private CompletableFuture<Void> askOtherPlugins(@NotNull Set<String> names, @NotNull People people,
                                                    @NotNull Map<String, Value> found) {
        if (names.isEmpty() || otherPlugins == null) {
            return CompletableFuture.completedFuture(null);
        }
        final Set<String> waiting = ConcurrentHashMap.newKeySet();
        waiting.addAll(names);
        return CompletableFuture.supplyAsync(() -> CompletableFuture.allOf(names.stream()
                        .map(name -> askOtherPlugins(name, people)
                                .thenAccept(value -> value.ifPresent(present -> found.put(name, present)))
                                .thenRun(() -> waiting.remove(name)))
                        .toArray(CompletableFuture[]::new)), threads)
                .thenCompose(Function.identity())
                .completeOnTimeout(null, patience, TimeUnit.MILLISECONDS)
                .thenRun(() -> waiting.forEach(name -> {
                    found.put(name, Value.EMPTY);
                    explain(name, "took more than " + patience + " ms");
                }));
    }

    @NotNull
    private CompletableFuture<Optional<Value>> askOtherPlugins(@NotNull String name, @NotNull People people) {
        final OnlineUser person = people.about(name);
        if (person == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        final String placeholder = "%" + withoutPerson(name) + "%";
        return CompletableFuture.completedFuture(placeholder)
                .thenCompose(text -> otherPlugins.formatPlaceholders(text, person))
                .handle((value, error) -> {
                    if (error != null) {
                        explain(name, "failed", error.getCause() != null ? error.getCause() : error);
                        return Optional.of(Value.EMPTY);
                    }
                    if (placeholder.equals(value)) {
                        // Placeholders about a player have no value for the console
                        return person.isPlayer() || !name.contains("_") ? Optional.empty() : Optional.of(Value.EMPTY);
                    }
                    return Optional.of(value == null ? Value.EMPTY : isWrittenByOwner(withoutPerson(name))
                            ? Value.format(MineDownText.hex(value)) : Value.colored(value));
                });
    }

    @NotNull
    private static Executor createThreads() {
        final ThreadPoolExecutor threads = new ThreadPoolExecutor(THREADS, THREADS, 30, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(), task -> {
            final Thread thread = new Thread(task, "ChatterX placeholders");
            thread.setDaemon(true);
            return thread;
        });
        // They end when nobody talks for a while, and when the plugin stops
        threads.allowCoreThreadTimeOut(true);
        return threads;
    }

    private boolean isWrittenByOwner(@NotNull String name) {
        return plugin.getSettings().getPlaceholder().getMinedownExpansions().stream()
                .anyMatch(expansion -> name.regionMatches(true, 0, expansion + "_", 0, expansion.length() + 1));
    }

    private void explain(@NotNull String name, @NotNull String problem, @NotNull Throwable... error) {
        if (explained.add(name)) {
            plugin.log(Level.WARNING, "The placeholder %" + name + "% " + problem + ", so messages go without it. "
                    + "This is only said once.", error);
        }
    }

    /**
     * @return {@code sender_} for {@code sender_name}, and nothing for {@code name}
     */
    @NotNull
    private static String personOf(@NotNull String name) {
        return name.startsWith(SENDER) ? SENDER : name.startsWith(RECEIVER) ? RECEIVER : "";
    }

    @NotNull
    private static String withoutPerson(@NotNull String name) {
        return name.substring(personOf(name).length());
    }

    /**
     * @param values gives the value of a placeholder from its name and position, or {@code null} if it is only text
     */
    @NotNull
    private static String replace(@NotNull String text, @NotNull BiFunction<String, Integer, String> values) {
        final Matcher matcher = PLACEHOLDER.matcher(text);
        final StringBuilder replaced = new StringBuilder();
        int done = 0;
        for (int from = 0; matcher.find(from); ) {
            final String value = values.apply(matcher.group(1), matcher.start());
            if (value == null) {
                from = matcher.end() - 1; // The last sign may be the first one of the next placeholder
                continue;
            }
            replaced.append(text, done, matcher.start()).append(value);
            done = matcher.end();
            from = done;
        }
        return replaced.append(text, done, text.length()).toString();
    }

    /**
     * Whether this position is part of a command, an address or another setting, as in
     * {@code [text](suggest_command=/msg here)}, and not something that is shown
     */
    private static boolean isArgument(@NotNull String text, int position) {
        final int start = text.lastIndexOf("](", position);
        if (start < 0) {
            return false;
        }
        int depth = 1;
        for (int i = start + 2; i < position; i++) {
            depth += text.charAt(i) == '(' ? 1 : text.charAt(i) == ')' ? -1 : 0;
            if (depth == 0) {
                return false;
            }
        }
        String setting = "";
        for (Matcher matcher = SETTING.matcher(text.substring(start + 2, position)); matcher.find(); ) {
            setting = matcher.group(1);
        }
        return !SETTINGS_WITH_TEXT.contains(setting);
    }

    /**
     * Who the placeholders of a format are about
     *
     * @param main     has the placeholders without a prefix, such as {@code %name%}
     * @param sender   has the ones that start with {@code %sender_}
     * @param receiver has the ones that start with {@code %receiver_}
     */
    public record People(@NotNull OnlineUser main, @NotNull OnlineUser sender, @Nullable OnlineUser receiver) {

        @NotNull
        public static People of(@NotNull OnlineUser player) {
            return new People(player, player, null);
        }

        @Nullable
        private OnlineUser about(@NotNull String name) {
            return switch (personOf(name)) {
                case SENDER -> sender;
                case RECEIVER -> receiver;
                default -> main;
            };
        }

    }

    /**
     * @param text     what to put where the format is shown
     * @param argument what to put inside a command or an address
     */
    public record Value(@NotNull String text, @NotNull String argument) {

        private static final Value EMPTY = new Value("", "");

        /**
         * Written by the owner of the server: MineDown reads it
         */
        @NotNull
        public static Value format(@NotNull String text) {
            return new Value(text, text);
        }

        /**
         * Shown as it is
         */
        @NotNull
        public static Value text(@NotNull String text) {
            return new Value(MineDownText.escape(text), MineDownText.argument(text));
        }

        /**
         * Shown as it is, with its colors
         */
        @NotNull
        public static Value colored(@NotNull String text) {
            return new Value(MineDownText.colored(text), MineDownText.argument(text));
        }

    }

}

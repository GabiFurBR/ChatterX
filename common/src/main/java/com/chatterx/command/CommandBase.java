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

import com.chatterx.ChatterX;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Abstract, cross-platform representation of a plugin command
 */
public abstract class CommandBase {

    private static final String PERMISSION_PREFIX = "chatterx.command.";
    /**
     * What fits in the chat of the game. A modified one can write a command that covers the screen of everybody.
     */
    private static final int LONGEST_LINE = 256;

    protected final ChatterX plugin;
    protected final List<String> aliases;
    protected final String usage;
    protected boolean operatorOnly = false;
    private final String id;

    /**
     * @param id the name of the command in the documentation, used for its permission
     */
    public CommandBase(@NotNull String id, @NotNull List<String> aliases, @NotNull String usage, @NotNull ChatterX plugin) {
        if (aliases.isEmpty()) {
            throw new IllegalArgumentException("Command must have at least one alias");
        }
        this.id = id;
        this.aliases = aliases.stream().map(s -> s.toLowerCase(Locale.ENGLISH)).toList();
        this.usage = usage;
        this.plugin = plugin;
    }

    /**
     * Runs the command, if the player can use it. The platforms do not all check the permission before.
     */
    public final void execute(@NotNull OnlineUser player, @NotNull String[] args) {
        if (!canUse(player)) {
            plugin.getLocales().sendMessage(player, "error_no_permission");
            return;
        }
        final String line = String.join(" ", args);
        if (player.isPlayer() && line.length() > LONGEST_LINE) {
            args = line.substring(0, LONGEST_LINE).split(" ");
        }
        // Some platforms count a space at the end as one more argument
        int length = args.length;
        while (length > 0 && args[length - 1].isBlank()) {
            length--;
        }
        onExecute(player, Arrays.copyOf(args, length));
    }

    /**
     * @return what to suggest for the last argument, if the player can use the command
     */
    @NotNull
    public final List<String> suggest(@NotNull OnlineUser player, @NotNull String[] args) {
        return canUse(player) ? onTabComplete(player, args) : List.of();
    }

    public final boolean canUse(@NotNull OnlineUser player) {
        return player.hasPermission(getPermissions(), !operatorOnly);
    }

    /**
     * Fires when the command is executed
     *
     * @param player {@link OnlineUser} executing the command
     * @param args   Command arguments
     */
    protected abstract void onExecute(@NotNull OnlineUser player, @NotNull String[] args);

    /**
     * What should be returned when the player attempts to TAB complete the command
     *
     * @param player {@link OnlineUser} doing the TAB completion
     * @param args   Current command arguments
     * @return List of String arguments to offer TAB suggestions
     */
    @NotNull
    protected List<String> onTabComplete(@NotNull OnlineUser player, @NotNull String[] args) {
        return List.of();
    }

    /**
     * Whether a suggestion begins with what was already written, in any case
     */
    protected static boolean startsWith(@NotNull String suggestion, @NotNull String written) {
        return suggestion.regionMatches(true, 0, written, 0, written.length());
    }

    /**
     * Suggestions for a command with only one argument
     */
    @NotNull
    protected static List<String> complete(@NotNull String[] args, @NotNull Stream<String> suggestions) {
        if (args.length > 1) {
            return List.of();
        }
        final String written = args.length == 1 ? args[0] : "";
        return suggestions.filter(suggestion -> startsWith(suggestion, written)).toList();
    }

    /**
     * Get the primary command alias
     */
    @NotNull
    public String getName() {
        return aliases.get(0);
    }

    /**
     * Command aliases
     */
    @NotNull
    public List<String> getAliases() {
        return aliases.subList(1, aliases.size());
    }

    @NotNull
    public String getUsage() {
        return "/" + getName() + " " + usage;
    }

    /**
     * @return the permission of the command in the documentation, or {@code null} if it needs none
     */
    @Nullable
    public final String getPermission() {
        final List<String> permissions = getPermissions();
        return permissions.isEmpty() ? null : permissions.get(permissions.size() - 1);
    }

    /**
     * @return the permissions of the command. The first one that is set counts: a command that was renamed in the
     * configuration can have a permission with its new name.
     */
    @NotNull
    protected List<String> getPermissions() {
        return List.of(PERMISSION_PREFIX + getName(), PERMISSION_PREFIX + id);
    }

}

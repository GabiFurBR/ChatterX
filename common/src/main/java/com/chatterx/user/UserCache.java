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

package com.chatterx.user;

import lombok.NoArgsConstructor;
import com.chatterx.ChatterX;
import com.chatterx.channel.Channel;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A cache for persisting player data. Players change it from many threads at the same time.
 */
@NoArgsConstructor
public class UserCache {

    // Who each player last talked to in private. Not saved.
    private final Map<UUID, List<Contact>> conversations = new ConcurrentHashMap<>();

    // What the UserCacheStore saves
    protected final Map<UUID, String> playerChannels = new ConcurrentHashMap<>();
    protected final Map<UUID, SpyColor> localSpies = new ConcurrentHashMap<>();
    protected final Map<UUID, SpyColor> socialSpies = new ConcurrentHashMap<>();

    @NotNull
    public Optional<String> getPlayerChannel(@NotNull UUID uuid) {
        return Optional.ofNullable(playerChannels.get(uuid));
    }

    /**
     * @return who the player last talked to in private, starting with who wrote. Empty if there is nobody.
     */
    @NotNull
    public List<Contact> getConversation(@NotNull UUID uuid) {
        return conversations.getOrDefault(uuid, List.of());
    }

    public void setConversation(@NotNull OnlineUser player, @NotNull List<OnlineUser> people) {
        conversations.put(player.getUuid(), people.stream()
                .map(other -> new Contact(other.getUuid(), other.getName(), !player.canSee(other))).toList());
    }

    /**
     * Takes a player out of a private conversation: the others no longer answer to this player
     */
    public void leaveConversation(@NotNull UUID uuid) {
        final List<Contact> people = conversations.remove(uuid);
        if (people == null) {
            return;
        }
        for (Contact other : people) {
            conversations.computeIfPresent(other.uuid(), (id, conversation) -> {
                final List<Contact> left = conversation.stream().filter(contact -> !contact.uuid().equals(uuid)).toList();
                return left.isEmpty() ? null : left;
            });
        }
    }

    @NotNull
    public Map<OnlineUser, SpyColor> getSocialSpies(@NotNull List<OnlineUser> people, @NotNull ChatterX plugin) {
        final Map<OnlineUser, SpyColor> receivers = new LinkedHashMap<>();
        socialSpies.forEach((uuid, color) -> plugin.getPlayer(uuid)
                .filter(spy -> people.stream().noneMatch(person -> person.getUuid().equals(uuid)))
                .ifPresent(spy -> receivers.put(spy, color)));
        return receivers;
    }

    public boolean isSocialSpying(@NotNull OnlineUser player) {
        return socialSpies.containsKey(player.getUuid());
    }

    @NotNull
    public Map<OnlineUser, SpyColor> getLocalSpies(@NotNull String server, @NotNull ChatterX plugin) {
        final Map<OnlineUser, SpyColor> receivers = new LinkedHashMap<>();
        localSpies.forEach((uuid, color) -> plugin.getPlayer(uuid)
                .filter(spy -> !spy.getServerName().equals(server))
                .ifPresent(spy -> receivers.put(spy, color)));
        return receivers;
    }

    public boolean isLocalSpying(OnlineUser player) {
        return localSpies.containsKey(player.getUuid());
    }

    /**
     * Editor wrapper for the {@link UserCache}
     */
    public static class Editor extends UserCache {


        public void setPlayerChannel(@NotNull UUID uuid, @NotNull String channelId) {
            playerChannels.put(uuid, channelId);
        }

        /**
         * Switch the {@link OnlineUser}'s channel
         *
         * @param user    {@link OnlineUser} to switch the channel of
         * @param channelId ID of the channel to switch to
         */
        public void switchPlayerChannel(@NotNull OnlineUser user, @NotNull String channelId, @NotNull ChatterX plugin) {
            final Optional<Channel> optionalChannel = plugin.getChannels().getChannel(channelId);
            if (optionalChannel.isEmpty()) {
                plugin.getLocales().sendMessage(user, "error_invalid_channel");
                return;
            }

            final Channel channel = optionalChannel.get();
            if (!channel.canUserSend(user)) {
                plugin.getLocales().sendMessage(user, "error_no_permission_send", channel.getId());
                return;
            }
            setPlayerChannel(user.getUuid(), channel.getId());
            plugin.getLocales().sendMessage(user, "channel_switched", channel.getId());
        }

        public void setSocialSpy(@NotNull User user) {
            socialSpies.put(user.getUuid(), SpyColor.DEFAULT_SPY_COLOR);
        }

        public void setSocialSpy(@NotNull User user, @NotNull SpyColor spyColor) {
            socialSpies.put(user.getUuid(), spyColor);
        }

        public void removeSocialSpy(@NotNull User user) {
            socialSpies.remove(user.getUuid());
        }

        public void setLocalSpy(@NotNull User user) {
            localSpies.put(user.getUuid(), SpyColor.DEFAULT_SPY_COLOR);
        }

        public void setLocalSpy(@NotNull User user, @NotNull SpyColor spyColor) {
            localSpies.put(user.getUuid(), spyColor);
        }

        public void removeLocalSpy(@NotNull User user) {
            localSpies.remove(user.getUuid());
        }
    }

    /**
     * Someone in the last private conversation of a player
     *
     * @param hidden whether this person was hidden from the player at the time
     */
    public record Contact(@NotNull UUID uuid, @NotNull String name, boolean hidden) {
    }

    /**
     * Color used for displaying chat
     */
    public enum SpyColor {
        DARK_RED("&4"),
        RED("&c"),
        GOLD("&6"),
        YELLOW("&e"),
        DARK_GREEN("&2"),
        GREEN("&a"),
        AQUA("&b"),
        DARK_AQUA("&3"),
        DARK_BLUE("&1"),
        BLUE("&9"),
        LIGHT_PURPLE("&d"),
        DARK_PURPLE("&5"),
        WHITE("&f"),
        GRAY("&7"),
        DARK_GRAY("&8"),
        BLACK("&0");

        public static final SpyColor DEFAULT_SPY_COLOR = DARK_GRAY;
        public final String colorCode;

        SpyColor(@NotNull String colorCode) {
            this.colorCode = colorCode;
        }

        @NotNull
        public String getName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Optional<SpyColor> getColor(@NotNull String colorInput) {
            for (SpyColor color : SpyColor.values()) {
                if (color.colorCode.replace("&", "").equals(colorInput.replace("&", ""))
                        || color.name().equalsIgnoreCase(colorInput.toUpperCase())) {
                    return Optional.of(color);
                }
            }
            return Optional.empty();
        }
    }

}

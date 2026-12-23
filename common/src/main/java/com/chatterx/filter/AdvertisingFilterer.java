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

package com.chatterx.filter;

import com.chatterx.user.OnlineUser;
import de.exlll.configlib.Configuration;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A {@link ChatFilter} that filters against web links, domain names and public IP addresses, anywhere in a message
 */
public class AdvertisingFilterer extends ChatFilter {

    /**
     * Endings of domain names that nobody types by accident
     */
    private static final Set<String> ENDINGS = Set.of(
            "com", "net", "org", "info", "biz", "xyz", "icu", "moe", "io", "tv", "cc", "co", "ws", "ly", "pw", "tk", "cf",
            "gq", "au", "bg", "ch", "cl", "cn", "cz", "fi", "gr", "hr", "hu", "jp", "kr", "kz", "lt", "mx", "nl", "nz", "pl",
            "ru", "sk", "th", "tr", "tw", "ua", "uk", "uy", "vn", "рф", "рус", "укр", "бел", "срб", "中国", "中國", "한국"
    );
    /**
     * Endings that are also words, slang or file types: "sim.me passa", "boa.gg", "readme.md". They only make an
     * address next to a subdomain, a port or a path, as in play.server.me or discord.gg/abc
     */
    private static final Set<String> WORD_ENDINGS = Stream.concat(
            Arrays.stream(Locale.getISOCountries()).map(country -> country.toLowerCase(Locale.ROOT)),
            Stream.of("eu", "su", "ac", "agency", "app", "art", "best", "bet", "blog", "chat", "city", "click", "cloud",
                    "club", "cool", "design", "dev", "digital", "fun", "game", "games", "gay", "gold", "group", "host",
                    "life", "link", "live", "lol", "media", "monster", "network", "ninja", "one", "online", "party",
                    "plus", "press", "pro", "quest", "rocks", "run", "shop", "site", "social", "space", "store",
                    "studio", "team", "tech", "today", "top", "vip", "website", "wiki", "win", "world", "zone", "онлайн",
                    "сайт")
    ).collect(Collectors.toUnmodifiableSet());

    private static final Pattern LINK = Pattern.compile("(?:https?|ftp)://(\\S+)", Pattern.CASE_INSENSITIVE);
    /**
     * Words that may have dots, and the port and the path after them
     */
    private static final Pattern NAME = Pattern.compile(
            "([\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N}._-]*+)(:\\d{1,5}(?!\\d))?([/?#]\\S*+)?");

    private final List<Address> allowed;

    public AdvertisingFilterer(@NotNull FilterSettings settings) {
        super(settings);
        this.allowed = settings instanceof AdvertisingFilterSettings advertising
                ? advertising.getAllowedAddresses().stream().filter(address -> !address.isBlank()).map(Address::of).toList()
                : List.of();
    }

    @NotNull
    public static FilterSettings getDefaultSettings() {
        return new AdvertisingFilterSettings();
    }

    @Override
    public boolean isAllowed(@NotNull OnlineUser player, @NotNull String message) {
        final Matcher link = LINK.matcher(message);
        while (link.find()) {
            if (isAdvertising(Address.of(link.group(1)))) {
                return false;
            }
        }
        final Matcher name = NAME.matcher(message);
        while (name.find()) {
            // An empty label is punctuation between two words: "oi...play.server.net"
            final String[] parts = name.group(1).split("\\.{2,}");
            for (int i = 0; i < parts.length; i++) {
                final boolean last = i == parts.length - 1;
                if (hasAddress(parts[i], last && (name.group(2) != null || name.group(3) != null),
                        last && name.group(3) != null ? name.group(3) : "")) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean hasAddress(@NotNull String name, boolean isComplete, @NotNull String path) {
        final String[] labels = name.toLowerCase(Locale.ROOT).split("\\.");
        if (isPublicIp(labels) || (labels[0].equals("www") && labels.length > 2)) {
            return isAdvertising(new Address(String.join(".", labels), path));
        }
        // The longest name wins: server.com.br, not server.com. And server.com in "server.com.entra ai"
        for (int i = labels.length - 1; i > 0; i--) {
            final boolean last = i == labels.length - 1;
            if (ENDINGS.contains(labels[i]) || (WORD_ENDINGS.contains(labels[i]) && (i > 1 || (last && isComplete)))) {
                return isAdvertising(new Address(String.join(".", Arrays.copyOf(labels, i + 1)), last ? path : ""));
            }
        }
        return false;
    }

    private boolean isAdvertising(@NotNull Address address) {
        return allowed.stream().noneMatch(allowed -> allowed.covers(address));
    }

    private static boolean isPublicIp(@NotNull String[] labels) {
        if (labels.length != 4 || !Arrays.stream(labels).allMatch(label -> label.matches("\\d{1,3}"))) {
            return false;
        }
        final int[] parts = Arrays.stream(labels).mapToInt(Integer::parseInt).toArray();
        final boolean isPrivate = parts[0] == 0 || parts[0] == 10 || parts[0] == 127 || parts[0] >= 224
                || (parts[0] == 172 && parts[1] >= 16 && parts[1] <= 31)
                || (parts[0] == 192 && parts[1] == 168)
                || (parts[0] == 169 && parts[1] == 254);
        return !isPrivate && Arrays.stream(parts).allMatch(part -> part <= 255);
    }

    @Override
    @NotNull
    public String getDisallowedLocale() {
        return "error_chat_filter_advertising";
    }

    @Override
    @NotNull
    public String getIgnorePermission() {
        return "chatterx.ignore_filters.advertising";
    }

    /**
     * @param host the name or the IP, in lower case and without the port
     * @param path what comes after it, such as the code of an invite
     */
    private record Address(@NotNull String host, @NotNull String path) {

        private static Address of(@NotNull String text) {
            final String address = text.trim().replaceFirst("^\\w+://", "");
            final Matcher path = Pattern.compile("[/?#].*").matcher(address);
            final String host = path.find() ? address.substring(0, path.start()) : address;
            return new Address(host.toLowerCase(Locale.ROOT)
                    // https://user@server.net opens server.net
                    .replaceFirst("^.*@", "").replaceFirst(":\\d*$", "").replaceFirst("^www\\.", ""),
                    host.length() < address.length() ? path.group() : "");
        }

        private Address {
            path = path.replaceFirst("[/.,;:!?)\\]}'\"]+$", "");
        }

        /**
         * Whether an address is this one, a subdomain of it or, when this one has no path, any page of it
         */
        private boolean covers(@NotNull Address other) {
            return (other.host.equals(host) || other.host.endsWith("." + host))
                    && (path.isEmpty() || other.path.equals(path)
                    || Stream.of("/", "?", "#").anyMatch(next -> other.path.startsWith(path + next)));
        }

    }

    @Getter
    @Configuration
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static class AdvertisingFilterSettings extends FilterSettings {
        /**
         * Addresses that players can send, such as the one of the server. {@code example.net} also allows
         * {@code play.example.net}, and {@code discord.gg/abc} allows only that invite
         */
        public List<String> allowedAddresses = new ArrayList<>();

        /**
         * Until 1.0.0, the filter had only the options that every filter has
         */
        @NotNull
        public static AdvertisingFilterSettings from(@NotNull FilterSettings settings) {
            if (settings instanceof AdvertisingFilterSettings advertising) {
                return advertising;
            }
            final AdvertisingFilterSettings advertising = new AdvertisingFilterSettings();
            advertising.copy(settings);
            return advertising;
        }
    }

}

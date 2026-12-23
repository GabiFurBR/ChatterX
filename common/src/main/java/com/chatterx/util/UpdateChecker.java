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
package com.chatterx.util;

import org.jetbrains.annotations.NotNull;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the newest ChatterX release published on Modrinth. Nothing is downloaded.
 */
public class UpdateChecker {

    private static final URI VERSIONS = URI.create("https://api.modrinth.com/v2/project/chatterx/version");
    // Of each version, the number comes first and then whether it is a release
    private static final Pattern VERSION = Pattern.compile("\"(version_number|version_type)\"\\s*:\\s*\"([^\"]+)\"");

    private final Version current;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public UpdateChecker(@NotNull Version current) {
        this.current = current;
    }

    /**
     * @return the result, or an empty value when Modrinth cannot be reached or lists no release yet
     */
    @NotNull
    public CompletableFuture<Optional<Result>> check() {
        final HttpRequest request = HttpRequest.newBuilder(VERSIONS)
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", "ChatterX/" + current)
                .GET()
                .build();
        return client.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    if (response.statusCode() != 200) {
                        return Optional.<Result>empty();
                    }
                    return findLatest(response.body()).map(latest -> new Result(current, latest));
                })
                .exceptionally(error -> Optional.empty());
    }

    @NotNull
    static Optional<Version> findLatest(@NotNull String body) {
        Version latest = null;
        Version version = null;
        for (Matcher matcher = VERSION.matcher(body); matcher.find(); ) {
            if (matcher.group(1).equals("version_number")) {
                version = Version.fromString(matcher.group(2));
            } else if (version != null && matcher.group(2).equals("release") && !version.isPreRelease()
                    && (latest == null || version.compareTo(latest) > 0)) {
                latest = version;
            }
        }
        return Optional.ofNullable(latest);
    }

    public record Result(@NotNull Version current, @NotNull Version latest) {
        public boolean isUpToDate() {
            return current.compareTo(latest) >= 0;
        }
    }
}

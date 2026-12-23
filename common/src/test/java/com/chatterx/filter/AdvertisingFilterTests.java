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

import com.chatterx.user.TestOnlineUser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;

public class AdvertisingFilterTests {

    AdvertisingFilterer filterer = new AdvertisingFilterer(new ChatFilter.FilterSettings());

    @Test
    public void testSentence() {
        Assertions.assertTrue(filterer.isAllowed(new TestOnlineUser(), "This is an example sentence!"));
    }

    @Test
    public void testFullUrl() {
        Assertions.assertFalse(filterer.isAllowed(new TestOnlineUser(), "https://william278.net"));
    }

    @Test
    public void testPartialUrl() {
        Assertions.assertFalse(filterer.isAllowed(new TestOnlineUser(), "william278.net"));
    }

    @Test
    public void testSubDomainUrl() {
        Assertions.assertFalse(filterer.isAllowed(new TestOnlineUser(), "example.william278.net"));
    }

    @Test
    public void testSubDomainUrlWithPort() {
        Assertions.assertFalse(filterer.isAllowed(new TestOnlineUser(), "william278.net:25565"));
    }

    @Test
    public void testTopLevelDomain() {
        Assertions.assertTrue(filterer.isAllowed(new TestOnlineUser(), ".net"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "entra no play.outroserver.net", "venham jogar mc.outro.com.br agora", "PLAY.SERVER.COM.BR!",
            "(outroserver.net)", "ip:outroserver.net", "site.com.entra ai", "oi...play.outroserver.net",
            "discord.gg/abc123 entrem", "olha https://youtu.be/dQw4w9WgXcQ", "HTTPS://localhost/x", "t.me/grupo",
            "www.site.qualquer", "me chama em alguem@gmail.com", "сервер.рф", "играй на play.сервер.ru",
            "play.outroserver.me", "outroserver.me:25565", "play.outro.fun", "mine-craft_br.xyz",
            "ip 203.0.113.7:25565 aqui", "8.8.8.8", "203.0.113.7."})
    public void anAddressIsFoundAnywhereInTheMessage(String message) {
        Assertions.assertFalse(filterer.isAllowed(new TestOnlineUser(), message));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "oi.tudo bem", "sim.me passa", "foi.eu que fiz", "vc.eu", "ta.no mapa", "boa.gg", "ficou.top", "vai.pro spawn",
            "deu.pt", "kkk.rs", "...ok", "a.b.c", "e.g. isso", "https://", "www.",
            "1.21.4", "v1.0.1", "vou de 1.8.9 mesmo", "10.50", "1.000.000 de moedas", "1.2.3.4.5",
            "192.168.0.10:25565", "10.0.0.5", "127.0.0.1", "172.16.3.4", "999.1.1.1",
            "config.yml", "server.properties", "readme.md", "oi .Steve", "12:30", "http", "com net org"})
    public void normalConversationIsNotAdvertising(String message) {
        Assertions.assertTrue(filterer.isAllowed(new TestOnlineUser(), message));
    }

    @Test
    public void theOwnerCanAllowAddresses() {
        final AdvertisingFilterer filterer = allowing("meuserver.net", "https://www.Loja.com.br/", "discord.gg/abc",
                "203.0.113.7");

        for (String allowed : List.of("meuserver.net", "entra no play.meuserver.net", "MeuServer.net:25565", "meuserver.net/votar",
                "https://meuserver.net/loja?x=1", "loja.com.br", "www.loja.com.br/vip", "discord.gg/abc", "https://discord.gg/abc",
                "203.0.113.7:25565", "meuserver.net.vamos")) {
            Assertions.assertTrue(filterer.isAllowed(new TestOnlineUser(), allowed), allowed);
        }
        for (String other : List.of("meuserver.net.outro.com", "outromeuserver.net", "discord.gg/abcdef", "discord.gg/xyz",
                "meuserver.net e outro.net", "https://outro.net/meuserver.net", "https://meuserver.net@outro.net/")) {
            Assertions.assertFalse(filterer.isAllowed(new TestOnlineUser(), other), other);
        }
    }

    @Test
    public void aLongMessageIsCheckedQuickly() {
        final String message = "a.".repeat(20_000) + "-".repeat(20_000) + "a-".repeat(20_000);

        Assertions.assertTimeoutPreemptively(Duration.ofSeconds(2),
                () -> filterer.isAllowed(new TestOnlineUser(), message));
    }

    private static AdvertisingFilterer allowing(String... addresses) {
        final AdvertisingFilterer.AdvertisingFilterSettings settings =
                (AdvertisingFilterer.AdvertisingFilterSettings) AdvertisingFilterer.getDefaultSettings();
        settings.allowedAddresses = List.of(addresses);
        return new AdvertisingFilterer(settings);
    }

}

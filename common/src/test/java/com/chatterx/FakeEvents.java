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

package com.chatterx;

import com.chatterx.event.BroadcastMessageEvent;
import com.chatterx.event.ChatMessageEvent;
import com.chatterx.event.EventBase;
import com.chatterx.event.PrivateMessageEvent;
import com.chatterx.user.OnlineUser;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The events of the {@link FakeChatterX}, with nothing but their values.
 */
final class FakeEvents {

    private FakeEvents() {
    }

    abstract static class Base implements EventBase {
        private OnlineUser sender;
        private String message;
        private boolean cancelled;

        Base(@NotNull OnlineUser sender, @NotNull String message) {
            this.sender = sender;
            this.message = message;
        }

        @NotNull
        public OnlineUser getSender() {
            return sender;
        }

        public void setSender(@NotNull OnlineUser sender) {
            this.sender = sender;
        }

        @NotNull
        public String getMessage() {
            return message;
        }

        public void setMessage(@NotNull String message) {
            this.message = message;
        }

        @Override
        public boolean isCancelled() {
            return cancelled;
        }

        @Override
        public void setCancelled(boolean cancelled) {
            this.cancelled = cancelled;
        }
    }

    static final class Chat extends Base implements ChatMessageEvent {
        private String channelId;

        Chat(@NotNull OnlineUser sender, @NotNull String message, @NotNull String channelId) {
            super(sender, message);
            this.channelId = channelId;
        }

        @Override
        @NotNull
        public String getChannelId() {
            return channelId;
        }

        @Override
        public void setChannelId(@NotNull String channelId) {
            this.channelId = channelId;
        }
    }

    static final class PrivateChat extends Base implements PrivateMessageEvent {
        private List<OnlineUser> recipients;

        PrivateChat(@NotNull OnlineUser sender, @NotNull List<OnlineUser> recipients, @NotNull String message) {
            super(sender, message);
            this.recipients = recipients;
        }

        @Override
        @NotNull
        public List<OnlineUser> getRecipients() {
            return recipients;
        }

        @Override
        public void setRecipients(@NotNull List<OnlineUser> recipients) {
            this.recipients = recipients;
        }
    }

    static final class Broadcast extends Base implements BroadcastMessageEvent {
        Broadcast(@NotNull OnlineUser sender, @NotNull String message) {
            super(sender, message);
        }
    }

}

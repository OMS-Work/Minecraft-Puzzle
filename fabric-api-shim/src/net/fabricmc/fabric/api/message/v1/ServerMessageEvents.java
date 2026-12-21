/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package net.fabricmc.fabric.api.message.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Server message events accepted by Architectury; dispatch is not wired yet. */
public final class ServerMessageEvents {

    public interface AllowChatMessage {
        boolean allowChatMessage(PlayerChatMessage message, ServerPlayer sender, ChatType.Bound bound);
    }

    public interface AllowGameMessage {
        boolean allowGameMessage(MinecraftServer server, Component message, boolean overlay);
    }

    public interface AllowCommandMessage {
        boolean allowCommandMessage(PlayerChatMessage message, CommandSourceStack source, ChatType.Bound bound);
    }

    public interface ChatMessage {
        void onChatMessage(PlayerChatMessage message, ServerPlayer sender, ChatType.Bound bound);
    }

    public interface GameMessage {
        void onGameMessage(MinecraftServer server, Component message, boolean overlay);
    }

    public interface CommandMessage {
        void onCommandMessage(PlayerChatMessage message, CommandSourceStack source, ChatType.Bound bound);
    }

    public static final Event<AllowChatMessage> ALLOW_CHAT_MESSAGE = EventFactory.createArrayBacked(
            AllowChatMessage.class, listeners -> (message, sender, bound) -> {
                for (AllowChatMessage listener : listeners) {
                    if (!listener.allowChatMessage(message, sender, bound)) {
                        return false;
                    }
                }
                return true;
            });

    public static final Event<AllowGameMessage> ALLOW_GAME_MESSAGE = EventFactory.createArrayBacked(
            AllowGameMessage.class, listeners -> (server, message, overlay) -> {
                for (AllowGameMessage listener : listeners) {
                    if (!listener.allowGameMessage(server, message, overlay)) {
                        return false;
                    }
                }
                return true;
            });

    public static final Event<AllowCommandMessage> ALLOW_COMMAND_MESSAGE = EventFactory.createArrayBacked(
            AllowCommandMessage.class, listeners -> (message, source, bound) -> {
                for (AllowCommandMessage listener : listeners) {
                    if (!listener.allowCommandMessage(message, source, bound)) {
                        return false;
                    }
                }
                return true;
            });

    public static final Event<ChatMessage> CHAT_MESSAGE = EventFactory.createArrayBacked(ChatMessage.class,
            listeners -> (message, sender, bound) -> {
                for (ChatMessage listener : listeners) {
                    listener.onChatMessage(message, sender, bound);
                }
            });

    public static final Event<GameMessage> GAME_MESSAGE = EventFactory.createArrayBacked(GameMessage.class,
            listeners -> (server, message, overlay) -> {
                for (GameMessage listener : listeners) {
                    listener.onGameMessage(server, message, overlay);
                }
            });

    public static final Event<CommandMessage> COMMAND_MESSAGE = EventFactory.createArrayBacked(CommandMessage.class,
            listeners -> (message, source, bound) -> {
                for (CommandMessage listener : listeners) {
                    listener.onCommandMessage(message, source, bound);
                }
            });

    private ServerMessageEvents() {
    }
}
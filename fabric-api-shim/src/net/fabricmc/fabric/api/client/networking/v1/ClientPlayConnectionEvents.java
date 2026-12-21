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
package net.fabricmc.fabric.api.client.networking.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** Client play connection lifecycle callbacks. */
public final class ClientPlayConnectionEvents {

    @FunctionalInterface
    public interface Init {
        void onPlayInit(ClientPacketListener handler, Minecraft client);
    }

    @FunctionalInterface
    public interface Join {
        void onPlayReady(ClientPacketListener handler, PacketSender sender, Minecraft client);
    }

    @FunctionalInterface
    public interface Disconnect {
        void onPlayDisconnect(ClientPacketListener handler, Minecraft client);
    }

    public static final Event<Init> INIT = EventFactory.createArrayBacked(Init.class, listeners ->
            (handler, client) -> {
                for (Init listener : listeners) {
                    listener.onPlayInit(handler, client);
                }
            });

    public static final Event<Join> JOIN = EventFactory.createArrayBacked(Join.class, listeners ->
            (handler, sender, client) -> {
                for (Join listener : listeners) {
                    listener.onPlayReady(handler, sender, client);
                }
            });

    public static final Event<Disconnect> DISCONNECT = EventFactory.createArrayBacked(Disconnect.class, listeners ->
            (handler, client) -> {
                for (Disconnect listener : listeners) {
                    listener.onPlayDisconnect(handler, client);
                }
            });

    private ClientPlayConnectionEvents() {
    }
}
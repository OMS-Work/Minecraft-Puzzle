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
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl;

/** Client configuration-phase connection callbacks. */
public final class ClientConfigurationConnectionEvents {

    @FunctionalInterface
    public interface Init {
        void onConfigurationInit(ClientConfigurationPacketListenerImpl handler, Minecraft client);
    }

    @FunctionalInterface
    public interface Start {
        void onConfigurationStart(ClientConfigurationPacketListenerImpl handler, Minecraft client);
    }

    @FunctionalInterface
    public interface Complete {
        void onConfigurationComplete(ClientConfigurationPacketListenerImpl handler, Minecraft client);
    }

    @FunctionalInterface
    public interface Disconnect {
        void onConfigurationDisconnect(ClientConfigurationPacketListenerImpl handler, Minecraft client);
    }

    @FunctionalInterface
    public interface Ready {
        void onConfigurationReady(ClientConfigurationPacketListenerImpl handler, Minecraft client);
    }

    public static final Event<Init> INIT = EventFactory.createArrayBacked(Init.class, listeners ->
            (handler, client) -> {
                for (Init listener : listeners) {
                    listener.onConfigurationInit(handler, client);
                }
            });

    public static final Event<Start> START = EventFactory.createArrayBacked(Start.class, listeners ->
            (handler, client) -> {
                for (Start listener : listeners) {
                    listener.onConfigurationStart(handler, client);
                }
            });

    public static final Event<Complete> COMPLETE = EventFactory.createArrayBacked(Complete.class, listeners ->
            (handler, client) -> {
                for (Complete listener : listeners) {
                    listener.onConfigurationComplete(handler, client);
                }
            });

    public static final Event<Disconnect> DISCONNECT = EventFactory.createArrayBacked(Disconnect.class, listeners ->
            (handler, client) -> {
                for (Disconnect listener : listeners) {
                    listener.onConfigurationDisconnect(handler, client);
                }
            });

    public static final Event<Ready> READY = EventFactory.createArrayBacked(Ready.class, listeners ->
            (handler, client) -> {
                for (Ready listener : listeners) {
                    listener.onConfigurationReady(handler, client);
                }
            });

    private ClientConfigurationConnectionEvents() {
    }
}
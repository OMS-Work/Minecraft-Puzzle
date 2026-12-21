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
package net.fabricmc.fabric.api.networking.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;

/** Server configuration-phase connection events. */
public final class ServerConfigurationConnectionEvents {

    public interface Configure {
        void onSendConfiguration(ServerConfigurationPacketListenerImpl handler, MinecraftServer server);
    }

    public interface Disconnect {
        void onConfigureDisconnect(ServerConfigurationPacketListenerImpl handler, MinecraftServer server);
    }

    public static final Event<Configure> BEFORE_CONFIGURE = EventFactory.createArrayBacked(Configure.class,
            listeners -> (handler, server) -> {
                for (Configure listener : listeners) {
                    listener.onSendConfiguration(handler, server);
                }
            });

    public static final Event<Configure> CONFIGURE = EventFactory.createArrayBacked(Configure.class,
            listeners -> (handler, server) -> {
                for (Configure listener : listeners) {
                    listener.onSendConfiguration(handler, server);
                }
            });

    public static final Event<Disconnect> DISCONNECT = EventFactory.createArrayBacked(Disconnect.class,
            listeners -> (handler, server) -> {
                for (Disconnect listener : listeners) {
                    listener.onConfigureDisconnect(handler, server);
                }
            });

    private ServerConfigurationConnectionEvents() {
    }
}

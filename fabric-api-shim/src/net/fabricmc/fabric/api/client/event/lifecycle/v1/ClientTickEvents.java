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
package net.fabricmc.fabric.api.client.event.lifecycle.v1;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/** Fabric client tick events. */
public final class ClientTickEvents {

    @FunctionalInterface
    public interface StartTick {
        void onStartTick(Minecraft client);
    }

    @FunctionalInterface
    public interface EndTick {
        void onEndTick(Minecraft client);
    }

    @FunctionalInterface
    public interface StartWorldTick {
        void onStartTick(ClientLevel world);
    }

    @FunctionalInterface
    public interface EndWorldTick {
        void onEndTick(ClientLevel world);
    }

    public static final Event<StartTick> START_CLIENT_TICK = EventFactory.createArrayBacked(StartTick.class,
            listeners -> client -> {
                for (StartTick listener : listeners) {
                    listener.onStartTick(client);
                }
            });

    public static final Event<EndTick> END_CLIENT_TICK = EventFactory.createArrayBacked(EndTick.class,
            listeners -> client -> {
                for (EndTick listener : listeners) {
                    listener.onEndTick(client);
                }
            });

    public static final Event<StartWorldTick> START_WORLD_TICK = EventFactory.createArrayBacked(StartWorldTick.class,
            listeners -> world -> {
                for (StartWorldTick listener : listeners) {
                    listener.onStartTick(world);
                }
            });

    public static final Event<EndWorldTick> END_WORLD_TICK = EventFactory.createArrayBacked(EndWorldTick.class,
            listeners -> world -> {
                for (EndWorldTick listener : listeners) {
                    listener.onEndTick(world);
                }
            });

    private ClientTickEvents() {
    }
}
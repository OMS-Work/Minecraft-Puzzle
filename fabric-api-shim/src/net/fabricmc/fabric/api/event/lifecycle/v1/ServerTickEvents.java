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
package net.fabricmc.fabric.api.event.lifecycle.v1;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Minimal server tick events, dispatched from Puzzle's internal mixin. */
public final class ServerTickEvents {

    public interface StartTick {
        void onStartTick(MinecraftServer server);
    }

    public static final Event<StartTick> START_SERVER_TICK = new Event<>() {
        private final List<StartTick> listeners = new CopyOnWriteArrayList<>();

        @Override
        public void register(StartTick listener) {
            listeners.add(listener);
        }

        @Override
        public StartTick invoker() {
            return server -> {
                for (StartTick listener : listeners) {
                    listener.onStartTick(server);
                }
            };
        }
    };

    public interface StartWorldTick {
        void onStartTick(net.minecraft.server.level.ServerLevel world);
    }

    public static final Event<StartWorldTick> START_WORLD_TICK = new Event<>() {
        private final List<StartWorldTick> listeners = new CopyOnWriteArrayList<>();

        @Override
        public void register(StartWorldTick listener) {
            listeners.add(listener);
        }

        @Override
        public StartWorldTick invoker() {
            return world -> {
                for (StartWorldTick listener : listeners) {
                    listener.onStartTick(world);
                }
            };
        }
    };

    public interface EndWorldTick {
        void onEndTick(net.minecraft.server.level.ServerLevel world);
    }

    public static final Event<EndWorldTick> END_WORLD_TICK = new Event<>() {
        private final List<EndWorldTick> listeners = new CopyOnWriteArrayList<>();

        @Override
        public void register(EndWorldTick listener) {
            listeners.add(listener);
        }

        @Override
        public EndWorldTick invoker() {
            return world -> {
                for (EndWorldTick listener : listeners) {
                    listener.onEndTick(world);
                }
            };
        }
    };

    public interface EndTick {
        void onEndTick(MinecraftServer server);
    }

    public static final Event<EndTick> END_SERVER_TICK = new Event<>() {
        private final List<EndTick> listeners = new CopyOnWriteArrayList<>();

        @Override
        public void register(EndTick listener) {
            listeners.add(listener);
        }

        @Override
        public EndTick invoker() {
            return server -> {
                for (EndTick listener : listeners) {
                    listener.onEndTick(server);
                }
            };
        }
    };

    private ServerTickEvents() {
    }
}

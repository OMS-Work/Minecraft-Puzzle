/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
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

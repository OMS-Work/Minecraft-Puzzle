/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

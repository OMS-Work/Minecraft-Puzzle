/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.fabric.impl.registry.sync;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.Registry;

/**
 * Shim replacement for the registry-sync mixin-backed listener registry. Registries do not get the
 * mixin here, so a no-op wrapper keeps callers working instead of throwing "Unsupported registry".
 */
public interface ListenableRegistry<T> {

    Event<?> fabric_getAddObjectEvent();

    Event<?> fabric_getRemapEvent();

    static <T> ListenableRegistry<T> get(Registry<T> registry) {
        return new Simple<>();
    }

    final class Simple<T> implements ListenableRegistry<T> {

        private final Event<Object> add = new Event<>() {
            @Override
            public void register(Object listener) {
            }

            @Override
            public Object invoker() {
                return null;
            }
        };

        private final Event<Object> remap = new Event<>() {
            @Override
            public void register(Object listener) {
            }

            @Override
            public Object invoker() {
                return null;
            }
        };

        @Override
        public Event<?> fabric_getAddObjectEvent() {
            return add;
        }

        @Override
        public Event<?> fabric_getRemapEvent() {
            return remap;
        }
    }
}

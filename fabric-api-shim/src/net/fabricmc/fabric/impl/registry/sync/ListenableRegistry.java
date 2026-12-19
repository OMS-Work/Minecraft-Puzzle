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
package net.fabricmc.fabric.impl.registry.sync;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.Registry;

/** Shim replacement for the registry-sync mixin-backed listener registry. Registries do not get the mixin here, so a no-op wrapper keeps callers working instead of throwing "Unsupported registry". */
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

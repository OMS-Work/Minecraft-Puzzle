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

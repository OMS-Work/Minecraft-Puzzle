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

import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.event.registry.RegistryEntryAddedCallback;
import net.fabricmc.fabric.api.event.registry.RegistryIdRemapCallback;
import net.minecraft.core.Registry;

/** Event bridge for registries that do not get fabric-registry-sync's mixin. */
public interface ListenableRegistry<T> {

    Event<RegistryEntryAddedCallback<T>> fabric_getAddObjectEvent();

    Event<RegistryIdRemapCallback<T>> fabric_getRemapEvent();

    Map<Registry<?>, ListenableRegistry<?>> FALLBACK = new WeakHashMap<>();

    @SuppressWarnings("unchecked")
    static <T> ListenableRegistry<T> get(Registry<T> registry) {
        if (registry instanceof ListenableRegistry<?> listenable) {
            return (ListenableRegistry<T>) listenable;
        }
        synchronized (FALLBACK) {
            return (ListenableRegistry<T>) FALLBACK.computeIfAbsent(registry, ignored -> new Simple<>());
        }
    }

    final class Simple<T> implements ListenableRegistry<T> {

        private final Event<RegistryEntryAddedCallback<T>> add = createAddEvent();

        private final Event<RegistryIdRemapCallback<T>> remap = createRemapEvent();

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static <T> Event<RegistryEntryAddedCallback<T>> createAddEvent() {
            return (Event) EventFactory.createArrayBacked(RegistryEntryAddedCallback.class,
                    (RegistryEntryAddedCallback[] listeners) -> (rawId, id, object) -> {
                        for (RegistryEntryAddedCallback listener : listeners) {
                            listener.onEntryAdded(rawId, id, object);
                        }
                    });
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        private static <T> Event<RegistryIdRemapCallback<T>> createRemapEvent() {
            return (Event) EventFactory.createArrayBacked(RegistryIdRemapCallback.class,
                    (RegistryIdRemapCallback[] listeners) -> state -> {
                        for (RegistryIdRemapCallback listener : listeners) {
                            listener.onRemap(state);
                        }
                    });
        }

        @Override
        public Event<RegistryEntryAddedCallback<T>> fabric_getAddObjectEvent() {
            return add;
        }

        @Override
        public Event<RegistryIdRemapCallback<T>> fabric_getRemapEvent() {
            return remap;
        }
    }
}
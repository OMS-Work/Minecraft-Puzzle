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
package net.fabricmc.fabric.api.event.registry;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.impl.registry.sync.ListenableRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

@FunctionalInterface
public interface RegistryEntryAddedCallback<T> {

    void onEntryAdded(int rawId, ResourceLocation id, T object);

    static <T> Event<RegistryEntryAddedCallback<T>> event(Registry<T> registry) {
        return ListenableRegistry.get(registry).fabric_getAddObjectEvent();
    }

    static <T> void allEntries(Registry<T> registry, Consumer<Holder.Reference<T>> consumer) {
        event(registry).register((rawId, id, object) -> consumer.accept(registry.getHolder(id).orElseThrow()));
        registry.holders().toList().forEach(consumer);
    }
}
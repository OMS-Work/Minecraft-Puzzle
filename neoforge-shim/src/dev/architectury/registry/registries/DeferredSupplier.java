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
package dev.architectury.registry.registries;

import dev.architectury.utils.OptionalSupplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * Architectury deferred supplier: a lazy handle to a registry entry, with its registry and entry
 * ids.
 *
 * <p>Shape follows Architectury 13.x {@code dev.architectury.registry.registries.DeferredSupplier}.
 * The key defaults derive from {@link #getRegistryId()} and {@link #getId()}.</p>
 *
 * @param <T> registered value type
 */
public interface DeferredSupplier<T> extends OptionalSupplier<T> {

    /** Registry id this entry belongs to. */
    ResourceLocation getRegistryId();

    /** Entry id within the registry. */
    ResourceLocation getId();

    /** Registry resource key derived from {@link #getRegistryId()}. */
    default ResourceKey<Registry<T>> getRegistryKey() {
        return ResourceKey.createRegistryKey(getRegistryId());
    }

    /** Entry resource key derived from the registry key and {@link #getId()}. */
    default ResourceKey<T> getKey() {
        return ResourceKey.create(getRegistryKey(), getId());
    }
}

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

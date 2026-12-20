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

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Architectury registrar: the per-registry view over the shared family registry state.
 *
 * <p>Shape follows Architectury 13.x {@code dev.architectury.registry.registries.Registrar}. The
 * Puzzle implementation resolves entries through the family-neutral {@code RegistryService}
 * (STAGED→land→freeze path) and falls back to the vanilla registry; registration and lookup are
 * real, while deferred-entry listener firing is a listed residual for this slice.</p>
 *
 * @param <T> registered value type
 */
public interface Registrar<T> extends Iterable<T> {

    /** Wrap an existing entry id as a {@link RegistrySupplier}. */
    RegistrySupplier<T> delegate(ResourceLocation id);

    /** Wrap an already-registered value as a {@link RegistrySupplier}. */
    @SuppressWarnings("unchecked")
    default <R extends T> RegistrySupplier<R> wrap(R value) {
        return (RegistrySupplier<R>) delegate(Optional.ofNullable(value)
                .map(this::getId)
                .orElse(null));
    }

    /** Stage a deferred entry and return its supplier. */
    <R extends T> RegistrySupplier<R> register(ResourceLocation id, Supplier<R> supplier);

    /** Id of a registered value, or {@code null} when absent. */
    ResourceLocation getId(T value);

    /** Raw id of a registered value. */
    int getRawId(T value);

    /** Resource key of a registered value, if present. */
    Optional<ResourceKey<T>> getKey(T value);

    /** Resolve an entry by id from the family service / vanilla registry. */
    T get(ResourceLocation id);

    /** Resolve an entry by raw id from the vanilla registry. */
    T byRawId(int rawId);

    /** Whether an entry id is registered. */
    boolean contains(ResourceLocation id);

    /** Whether a value is registered. */
    boolean containsValue(T value);

    /** All registered entry ids. */
    Set<ResourceLocation> getIds();

    /** All registered entry key/value pairs. */
    Set<java.util.Map.Entry<ResourceKey<T>, T>> entrySet();

    /** Registry resource key this registrar backs. */
    ResourceKey<? extends Registry<T>> key();

    /** Holder for a registered entry key, if present. */
    Holder<T> getHolder(ResourceKey<T> key);

    /** Holder for a registered entry id, if present. */
    default Holder<T> getHolder(ResourceLocation id) {
        return getHolder(ResourceKey.create(key(), id));
    }

    /** Register a listener on an existing supplier. */
    @SuppressWarnings("unchecked")
    default <R extends T> void listen(RegistrySupplier<R> supplier, Consumer<R> consumer) {
        listen(supplier.getId(), (Consumer<T>) consumer);
    }

    /** Register a listener fired when the entry resolves (deferred firing is a residual). */
    void listen(ResourceLocation id, Consumer<T> consumer);
}

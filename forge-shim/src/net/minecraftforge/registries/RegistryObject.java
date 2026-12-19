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
package net.minecraftforge.registries;

import dev.puzzle.platform.forge.family.registry.RegistryService;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Forge's {@code RegistryObject}: a lazy handle to an entry staged in a {@link DeferredRegister}. */
public final class RegistryObject<T> implements Supplier<T> {

    private final ResourceLocation id;
    private final ResourceKey<T> key;
    // Family delegation: resolves value/presence through the shared family RegistryService.
    private final RegistryService<Object> familyService;
    private final String familyRegistryKey;
    private final String familyId;
    // Bound NeoForge holder for API/holder parity; resolved lazily from the vanilla registry by
    // consumers. Not mirrored into the NeoForge Pending queue.
    @SuppressWarnings("rawtypes")
    private final net.neoforged.neoforge.registries.DeferredHolder holder;

    @SuppressWarnings("rawtypes")
    RegistryObject(ResourceLocation id, ResourceKey<T> key,
                   RegistryService<Object> familyService,
                   String familyRegistryKey, String familyId,
                   net.neoforged.neoforge.registries.DeferredHolder holder) {
        this.id = id;
        this.key = key;
        this.familyService = familyService;
        this.familyRegistryKey = familyRegistryKey;
        this.familyId = familyId;
        this.holder = holder;
    }

    @Override
    @SuppressWarnings("unchecked")
    public T get() {
        return (T) familyService.value(familyRegistryKey, familyId).orElse(null);
    }

    public ResourceLocation getId() {
        return id;
    }

    public ResourceKey<T> getKey() {
        return key;
    }

    public boolean isPresent() {
        return familyService.isPresent(familyRegistryKey, familyId);
    }

    public Stream<T> stream() {
        T value = get();
        return value == null ? Stream.empty() : Stream.of(value);
    }

    public void ifPresent(Consumer<? super T> consumer) {
        T value = get();
        if (value != null) {
            consumer.accept(value);
        }
    }

    public RegistryObject<T> filter(Predicate<? super T> predicate) {
        return this;
    }

    public <U> Optional<U> map(Function<? super T, ? extends U> mapper) {
        return Optional.ofNullable(get()).map(mapper);
    }

    public <U> Optional<U> flatMap(Function<? super T, ? extends Optional<? extends U>> mapper) {
        return Optional.ofNullable(get()).flatMap(mapper);
    }

    public <U> Supplier<U> lazyMap(Function<? super T, ? extends U> mapper) {
        return () -> get() == null ? null : mapper.apply(get());
    }

    public T orElse(T other) {
        T value = get();
        return value != null ? value : other;
    }

    public T orElseGet(Supplier<? extends T> other) {
        T value = get();
        return value != null ? value : other.get();
    }

    public <X extends Throwable> T orElseThrow(Supplier<? extends X> exceptionSupplier) throws X {
        T value = get();
        if (value == null) {
            throw exceptionSupplier.get();
        }
        return value;
    }

    public Optional<Holder<T>> getHolder() {
        return Optional.ofNullable(holder).map(h -> (Holder<T>) h);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof RegistryObject<?> object && id.equals(object.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
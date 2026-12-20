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
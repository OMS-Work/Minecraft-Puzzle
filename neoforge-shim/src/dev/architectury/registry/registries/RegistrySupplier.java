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

import com.mojang.datafixers.util.Either;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * Architectury registry supplier: a lazy {@link Holder} handle to one registered entry.
 *
 * <p>Shape follows Architectury 13.x {@code dev.architectury.registry.registries.RegistrySupplier}.
 * The Puzzle implementation resolves its value through the owning {@link Registrar} (family
 * {@code RegistryService} + vanilla registry fallback) and delegates {@link Holder} methods to the
 * resolved vanilla holder, falling back to a direct holder for already-wrapped values.</p>
 *
 * @param <T> registered value type
 */
public interface RegistrySupplier<T> extends DeferredSupplier<T>, Holder<T> {

    /** Manager that owns the registrar this supplier belongs to. */
    RegistrarManager getRegistrarManager();

    /** Registrar this supplier belongs to. */
    Registrar<T> getRegistrar();

    /** Register a listener fired when this entry resolves. */
    default void listen(Consumer<T> consumer) {
        getRegistrar().listen(this, consumer);
    }

    /**
     * Holder-backed implementation used by {@link Registrar} / {@link DeferredRegister}.
     *
     * @param <T> registered value type
     */
    final class HolderBacked<T> implements RegistrySupplier<T> {

        private final RegistrarManager manager;
        private final Registrar<T> registrar;
        private final ResourceLocation registryId;
        private final ResourceLocation id;
        private final ResourceKey<T> key;
        private final T fixedValue;

        HolderBacked(RegistrarManager manager, Registrar<T> registrar,
                     ResourceLocation registryId, ResourceLocation id, ResourceKey<T> key) {
            this(manager, registrar, registryId, id, key, null);
        }

        HolderBacked(RegistrarManager manager, Registrar<T> registrar,
                     ResourceLocation registryId, ResourceLocation id, ResourceKey<T> key, T fixedValue) {
            this.manager = manager;
            this.registrar = registrar;
            this.registryId = registryId;
            this.id = id;
            this.key = key;
            this.fixedValue = fixedValue;
        }

        @Override
        public RegistrarManager getRegistrarManager() {
            return manager;
        }

        @Override
        public Registrar<T> getRegistrar() {
            return registrar;
        }

        @Override
        public ResourceLocation getRegistryId() {
            return registryId;
        }

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        public ResourceKey<T> getKey() {
            return key;
        }

        @Override
        public T get() {
            return fixedValue != null ? fixedValue : registrar.get(id);
        }

        @Override
        public boolean isPresent() {
            return get() != null;
        }

        private Holder<T> holder() {
            Holder<T> resolved = registrar.getHolder(key);
            if (resolved != null) {
                return resolved;
            }
            T value = get();
            return value == null ? null : Holder.direct(value);
        }

        // ------------------------------------------------------------ Holder delegation

        @Override
        public T value() {
            Holder<T> h = holder();
            return h == null ? null : h.value();
        }

        @Override
        public boolean isBound() {
            Holder<T> h = holder();
            return h != null && h.isBound();
        }

        @Override
        public boolean is(ResourceLocation location) {
            return id.equals(location);
        }

        @Override
        public boolean is(ResourceKey<T> other) {
            return key.equals(other);
        }

        @Override
        public boolean is(Predicate<ResourceKey<T>> predicate) {
            return predicate.test(key);
        }

        @Override
        public boolean is(TagKey<T> tag) {
            return false;
        }

        @Override
        public boolean is(Holder<T> other) {
            return other == this;
        }

        @Override
        public Stream<TagKey<T>> tags() {
            return Stream.empty();
        }

        @Override
        public Either<ResourceKey<T>, T> unwrap() {
            return Either.left(key);
        }

        @Override
        public Optional<ResourceKey<T>> unwrapKey() {
            return Optional.of(key);
        }

        @Override
        public Holder.Kind kind() {
            return Holder.Kind.REFERENCE;
        }

        @Override
        public boolean canSerializeIn(HolderOwner<T> owner) {
            return isPresent();
        }
    }
}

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
package net.darkhax.bookshelf.common.api.function;

import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

/**
 * Compact puzzle fallback for the Bookshelf {@code CachedSupplier} lazy holder.
 *
 * Mirrors the 1.21.1 / 21.1.60 shape (delegate + cached flag + cached value)
 * closely enough for the dedicated-server bootstrap path. The real Bookshelf
 * class ships inside the mod jar; this shim backs the parent-loaded
 * {@code Services} fallback so the field descriptor resolves on every loader.
 */
public class CachedSupplier<T> implements Supplier<T> {

    private final Supplier<T> delegate;
    private boolean cached;
    private T cachedValue;

    protected CachedSupplier(Supplier<T> delegate) {
        this.delegate = delegate;
    }

    @Override
    public T get() {
        if (!isCached()) {
            this.cachedValue = this.delegate.get();
            this.cached = true;
        }
        return this.cachedValue;
    }

    public void invalidate() {
        this.cached = false;
        this.cachedValue = null;
    }

    public boolean isCached() {
        return this.cached;
    }

    public void ifCached(Consumer<T> consumer) {
        if (isCached()) {
            consumer.accept(get());
        }
    }

    public void ifPresent(Consumer<T> consumer) {
        if (this.cachedValue != null) {
            consumer.accept(get());
        }
    }

    public void apply(Consumer<T> consumer) {
        consumer.accept(get());
    }

    @SuppressWarnings("unchecked")
    public <X> CachedSupplier<X> cast() {
        return (CachedSupplier<X>) this;
    }

    public static <T> CachedSupplier<T> singleton(T value) {
        return cache(() -> value);
    }

    public static <T> CachedSupplier<T> cache(Supplier<T> delegate) {
        return new CachedSupplier<>(delegate);
    }

    public static <T> CachedSupplier<T> of(Registry<T> registry, String namespace, String path) {
        return of(registry, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    public static <T> CachedSupplier<T> of(Registry<T> registry, ResourceLocation location) {
        return cache(() -> registry.get(location));
    }
}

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

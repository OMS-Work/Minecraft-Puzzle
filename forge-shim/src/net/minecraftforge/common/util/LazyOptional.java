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
package net.minecraftforge.common.util;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Minimal faithful shape of Forge's {@code LazyOptional<T>} (Forge 1.21.1, {@code common.util}).
 *
 * <p>Wraps a lazy supplier of the capability instance; the resolved instance is cached until
 * {@link #invalidate()} is called. This lane implements the container/query contract
 * ({@code of/empty/resolve/isPresent/ifPresent/orElse/map/cast/invalidate}); the real Forge
 * invalidation lifecycle on entity/te removal is driven by the attach event wiring in
 * {@code AttachCapabilitiesEvent}.</p>
 *
 * @param <T> capability instance type
 */
public final class LazyOptional<T> {

    private static final LazyOptional<?> EMPTY = new LazyOptional<>(() -> null);

    private final Supplier<T> supplier;
    private T cached;
    private boolean resolved;

    private LazyOptional(Supplier<T> supplier) {
        this.supplier = supplier;
    }

    /** Wrap a concrete instance. */
    public static <T> LazyOptional<T> of(T instance) {
        return of(() -> instance);
    }

    /** Wrap a lazy supplier; the instance is resolved on first access. */
    public static <T> LazyOptional<T> of(Supplier<T> supplier) {
        Objects.requireNonNull(supplier, "supplier");
        return new LazyOptional<>(supplier);
    }

    /** Shared empty optional (no instance present). */
    @SuppressWarnings("unchecked")
    public static <T> LazyOptional<T> empty() {
        return (LazyOptional<T>) EMPTY;
    }

    /** Resolve and cache the instance; {@code null} when the supplier yields no capability. */
    public T resolve() {
        if (!resolved) {
            cached = supplier.get();
            resolved = true;
        }
        return cached;
    }

    /** Whether a non-null instance resolves from this optional. */
    public boolean isPresent() {
        return resolve() != null;
    }

    /** Invoke the consumer when a non-null instance is present. */
    public void ifPresent(Consumer<T> consumer) {
        T value = resolve();
        if (value != null) {
            consumer.accept(value);
        }
    }

    /** Map the resolved instance through {@code mapper}; empty when absent. */
    public <U> LazyOptional<U> map(Function<T, U> mapper) {
        T value = resolve();
        return value == null ? LazyOptional.empty() : LazyOptional.of(mapper.apply(value));
    }

    /** Fall back to {@code other} when no instance resolves. */
    public T orElse(T other) {
        T value = resolve();
        return value == null ? other : value;
    }

    /** Cast the optional to another capability type (caller verifies compatibility). */
    @SuppressWarnings("unchecked")
    public <U> LazyOptional<U> cast() {
        return (LazyOptional<U>) this;
    }

    /** Drop the cached instance; the supplier is re-resolved on next access. */
    public void invalidate() {
        resolved = false;
        cached = null;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof LazyOptional<?> that)) {
            return false;
        }
        return Objects.equals(resolve(), that.resolve());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(resolve());
    }

    @Override
    public String toString() {
        return "LazyOptional[" + (isPresent() ? String.valueOf(resolve()) : "empty") + "]";
    }
}

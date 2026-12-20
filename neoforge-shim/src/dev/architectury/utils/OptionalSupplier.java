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
package dev.architectury.utils;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Architectury {@code OptionalSupplier}: a supplier that may or may not have resolved its value.
 *
 * <p>Shape follows Architectury 13.x {@code dev.architectury.utils.OptionalSupplier}; the default
 * methods are implemented against {@link #isPresent()} so subclasses only supply the value itself.</p>
 *
 * @param <T> supplied value type
 */
public interface OptionalSupplier<T> extends Supplier<T> {

    /** Whether a resolved value is available right now. */
    boolean isPresent();

    /** Resolved value, or {@code null} when absent. */
    default T getOrNull() {
        return isPresent() ? get() : null;
    }

    /** Value wrapped in {@link Optional} (empty when absent). */
    default Optional<T> toOptional() {
        return isPresent() ? Optional.of(get()) : Optional.empty();
    }

    /** Run the consumer with the value when present. */
    default void ifPresent(Consumer<? super T> consumer) {
        if (isPresent()) {
            consumer.accept(get());
        }
    }

    /** Run the consumer when present, otherwise the fallback runnable. */
    default void ifPresentOrElse(Consumer<? super T> consumer, Runnable fallback) {
        if (isPresent()) {
            consumer.accept(get());
        } else {
            fallback.run();
        }
    }

    /** Single-element stream when present, empty otherwise. */
    default Stream<T> stream() {
        return isPresent() ? Stream.of(get()) : Stream.empty();
    }

    /** Value, or {@code other} when absent. */
    default T orElse(T other) {
        return isPresent() ? get() : other;
    }

    /** Value, or a value supplied by {@code other} when absent. */
    default T orElseGet(Supplier<? extends T> other) {
        return isPresent() ? get() : other.get();
    }
}

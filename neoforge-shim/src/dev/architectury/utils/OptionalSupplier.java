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

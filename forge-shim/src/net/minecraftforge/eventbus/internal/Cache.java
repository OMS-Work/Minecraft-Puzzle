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
package net.minecraftforge.eventbus.internal;

import java.util.function.Function;

/**
 * Key → value cache abstraction mirrored after
 * {@code net.minecraftforge.eventbus.internal.Cache} in {@code eventbus-6.2.33.jar}
 * (shape verified with {@code javap}).
 *
 * <p>Two backends are provided, matching the reference: {@link CacheConcurrent}
 * (default, {@code ConcurrentHashMap} guarded by a lock) and {@link CacheCopyOnWrite}
 * (readable snapshot rebuilt on write). {@link #create()} selects the backend through the
 * {@code eb.cache_type} system property ({@code concurrent} or {@code copy}), matching the
 * reference bus.</p>
 *
 * @param <K> cache key type
 * @param <V> cached value type
 */
public interface Cache<K, V> {

    /** Returns the cached value for {@code key}, or {@code null} when absent. */
    V get(K key);

    /** Returns the cached value, computing it through {@code mappingFunction} on a miss. */
    default V computeIfAbsent(K key, Function<K, V> mappingFunction) {
        return computeIfAbsent(key, Function.identity(), mappingFunction);
    }

    /**
     * Returns the cached value; on a miss first derives an intermediate {@code I} from the key,
     * then the cached value from that intermediate, mirroring the reference two-stage lookup.
     */
    <I> V computeIfAbsent(K key, Function<K, I> intermediate, Function<I, V> mappingFunction);

    /** Selects the backend the reference bus picks through the {@code eb.cache_type} property. */
    static <K, V> Cache<K, V> create() {
        String type = System.getProperty("eb.cache_type");
        if (type == null || "concurrent".equals(type)) {
            return new CacheConcurrent<>();
        }
        if ("copy".equals(type)) {
            return new CacheCopyOnWrite<>();
        }
        throw new IllegalArgumentException("Unknown eb.cache_type: " + type);
    }
}

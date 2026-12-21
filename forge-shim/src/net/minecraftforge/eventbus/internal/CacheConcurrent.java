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

import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Concurrent {@link Cache} backend, mirrored after
 * {@code net.minecraftforge.eventbus.internal.CacheConcurrent} in {@code eventbus-6.2.33.jar}.
 * A {@code ConcurrentHashMap} backs the store; writes hold a per-cache lock with a
 * double-checked lookup, so a missed computation is stored exactly once.
 */
public final class CacheConcurrent<K, V> implements Cache<K, V> {

    private final ConcurrentHashMap<K, V> map = new ConcurrentHashMap<>(32);
    private final Object lock = new Object();

    @Override
    public V get(K key) {
        return map.get(key);
    }

    @Override
    public <I> V computeIfAbsent(K key, Function<K, I> intermediate, Function<I, V> mappingFunction) {
        V existing = map.get(key);
        if (existing != null) {
            return existing;
        }
        I derived = intermediate.apply(key);
        synchronized (lock) {
            existing = map.get(key);
            if (existing == null) {
                existing = mappingFunction.apply(derived);
                map.put(key, existing);
            }
            return existing;
        }
    }

    ConcurrentHashMap<K, V> map() {
        return map;
    }

    Object lock() {
        return lock;
    }
}

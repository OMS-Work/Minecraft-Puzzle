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

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.IntFunction;

/**
 * Copy-on-write {@link Cache} backend, mirrored after
 * {@code net.minecraftforge.eventbus.internal.CacheCopyOnWrite} in {@code eventbus-6.2.33.jar}.
 * Reads hit a volatile readable snapshot; each write rebuilds that snapshot under the lock.
 */
public final class CacheCopyOnWrite<K, V> implements Cache<K, V> {

    private final Object lock = new Object();
    private final IntFunction<Map<K, V>> factory;
    private final Map<K, V> map;
    private volatile Map<K, V> readable;

    CacheCopyOnWrite(IntFunction<Map<K, V>> factory) {
        this.factory = factory;
        this.map = factory.apply(32);
        this.readable = this.map;
    }

    CacheCopyOnWrite() {
        this(HashMap::new);
    }

    @Override
    public V get(K key) {
        return readable.get(key);
    }

    @Override
    public <I> V computeIfAbsent(K key, Function<K, I> intermediate, Function<I, V> mappingFunction) {
        V existing = readable.get(key);
        if (existing != null) {
            return existing;
        }
        I derived = intermediate.apply(key);
        synchronized (lock) {
            existing = map.get(key);
            if (existing == null) {
                existing = mappingFunction.apply(derived);
                map.put(key, existing);
                Map<K, V> snapshot = factory.apply(map.size());
                snapshot.putAll(map);
                readable = snapshot;
            }
            return existing;
        }
    }
}

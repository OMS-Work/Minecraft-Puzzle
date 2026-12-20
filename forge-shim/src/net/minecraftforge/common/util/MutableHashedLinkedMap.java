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
package net.minecraftforge.common.util;

import java.util.AbstractMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Insertion-ordered mutable map with the Forge {@code MutableHashedLinkedMap} surface. */
public class MutableHashedLinkedMap<K, V> implements Iterable<Map.Entry<K, V>> {

    public static final Object BASIC = new Object();
    public static final Object IDENTITY = new Object();

    private final LinkedHashMap<K, V> delegate = new LinkedHashMap<>();

    public MutableHashedLinkedMap() {
    }

    public MutableHashedLinkedMap(Object strategy) {
    }

    public MutableHashedLinkedMap(Object strategy, Object mergeFunction) {
    }

    public V put(K key, V value) {
        return delegate.put(key, value);
    }

    public boolean contains(K key) {
        return delegate.containsKey(key);
    }

    public boolean isEmpty() {
        return delegate.isEmpty();
    }

    public V remove(K key) {
        return delegate.remove(key);
    }

    public V get(K key) {
        return delegate.get(key);
    }

    @Override
    public Iterator<Map.Entry<K, V>> iterator() {
        return delegate.entrySet().iterator();
    }

    public V putFirst(K key, V value) {
        LinkedHashMap<K, V> next = new LinkedHashMap<>();
        next.put(key, value);
        next.putAll(delegate);
        delegate.clear();
        delegate.putAll(next);
        return value;
    }

    public V putAfter(K after, K key, V value) {
        return insertRelative(after, key, value, false);
    }

    public V putBefore(K before, K key, V value) {
        return insertRelative(before, key, value, true);
    }

    private V insertRelative(K anchor, K key, V value, boolean before) {
        if (anchor == null || !delegate.containsKey(anchor)) {
            delegate.put(key, value);
            return value;
        }
        LinkedHashMap<K, V> next = new LinkedHashMap<>();
        for (Map.Entry<K, V> entry : delegate.entrySet()) {
            if (entry.getKey().equals(anchor) && before) {
                next.put(key, value);
            }
            next.put(entry.getKey(), entry.getValue());
            if (entry.getKey().equals(anchor) && !before) {
                next.put(key, value);
            }
        }
        delegate.clear();
        delegate.putAll(next);
        return value;
    }

    public Iterable<Map.Entry<K, V>> entries() {
        return delegate.entrySet();
    }

    public static <K, V> Map.Entry<K, V> entry(K key, V value) {
        return new AbstractMap.SimpleImmutableEntry<>(key, value);
    }
}

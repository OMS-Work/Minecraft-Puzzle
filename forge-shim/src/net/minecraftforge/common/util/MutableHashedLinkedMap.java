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

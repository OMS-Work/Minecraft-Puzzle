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
package net.neoforged.neoforge.attachment;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/** In-memory attachment storage backing the default methods of {@link IAttachmentHolder} and {@link AttachmentHolder}. */
public final class AttachmentStore {

    private static final Map<Object, Map<AttachmentType<?>, Object>> DATA = new WeakHashMap<>();
    private static final Object LOCK = new Object();

    private AttachmentStore() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(Object holder, AttachmentType<T> type) {
        if (holder == null || type == null) {
            return type == null ? null : type.defaultValue();
        }
        synchronized (LOCK) {
            Map<AttachmentType<?>, Object> map = DATA.get(holder);
            if (map != null && map.containsKey(type)) {
                return (T) map.get(type);
            }
            T value = type.defaultValue();
            if (map == null) {
                map = new HashMap<>();
                DATA.put(holder, map);
            }
            map.put(type, value);
            return value;
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> Optional<T> getIfPresent(Object holder, AttachmentType<T> type) {
        if (holder == null || type == null) {
            return Optional.empty();
        }
        synchronized (LOCK) {
            Map<AttachmentType<?>, Object> map = DATA.get(holder);
            if (map == null || !map.containsKey(type)) {
                return Optional.empty();
            }
            return Optional.ofNullable((T) map.get(type));
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T getOrNull(Object holder, AttachmentType<T> type) {
        if (holder == null || type == null) {
            return null;
        }
        synchronized (LOCK) {
            Map<AttachmentType<?>, Object> map = DATA.get(holder);
            if (map == null || !map.containsKey(type)) {
                return null;
            }
            return (T) map.get(type);
        }
    }

    public static <T> boolean has(Object holder, AttachmentType<T> type) {
        if (holder == null || type == null) {
            return false;
        }
        synchronized (LOCK) {
            Map<AttachmentType<?>, Object> map = DATA.get(holder);
            return map != null && map.containsKey(type);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T set(Object holder, AttachmentType<T> type, T value) {
        if (holder == null || type == null) {
            return value;
        }
        synchronized (LOCK) {
            Map<AttachmentType<?>, Object> map = DATA.get(holder);
            if (map == null) {
                map = new HashMap<>();
                DATA.put(holder, map);
            }
            Object previous = map.put(type, value);
            return (T) previous;
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> T remove(Object holder, AttachmentType<T> type) {
        if (holder == null || type == null) {
            return null;
        }
        synchronized (LOCK) {
            Map<AttachmentType<?>, Object> map = DATA.get(holder);
            if (map == null) {
                return null;
            }
            Object previous = map.remove(type);
            if (map.isEmpty()) {
                DATA.remove(holder);
            }
            return (T) previous;
        }
    }
}

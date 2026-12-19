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

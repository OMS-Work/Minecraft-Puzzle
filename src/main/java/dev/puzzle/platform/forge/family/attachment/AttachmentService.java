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
package dev.puzzle.platform.forge.family.attachment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/** 平台无关的附件（capability/attachment）底层抽象（重构方案 §3.5 / §4.1，ADR-0003 阶段 E）。 */
public final class AttachmentService {

    /** Immutable snapshot entry: attachment key + attached value. */
    public record Entry(String key, Object value) {
        public Entry {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(value, "value");
        }
    }

    /** Internal stored record: value plus an optional remove callback. */
    private record Stored(String key, Object value, Consumer<Object> onRemove) {
    }

    /** owner → (key → stored). Weak keys so detached objects are collected with their attachments. */
    private final Map<Object, Map<String, Stored>> data = new WeakHashMap<>();

    /** key → neutral serializer; attachment keys without a serializer are passed through as-is. */
    private final Map<String, AttachmentSerializer<?>> serializers = new LinkedHashMap<>();
    private final Object lock = new Object();

    /** Shared global service backing the Forge capability lane. */
    private static final AttachmentService GLOBAL = new AttachmentService();

    public AttachmentService() {
    }

    /** The shared global attachment service. */
    public static AttachmentService global() {
        return GLOBAL;
    }

    /** Attach a value to owner under key. */
    public <T> void attach(Object owner, String key, T value) {
        attach(owner, key, value, null);
    }

    /** Attach a value with an optional remove callback. */
    @SuppressWarnings("unchecked")
    public <T> void attach(Object owner, String key, T value, Consumer<T> onRemove) {
        Objects.requireNonNull(owner, "owner");
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("attachment key must not be blank");
        }
        Objects.requireNonNull(value, "value");
        Consumer<Object> callback = onRemove == null ? null : (Consumer<Object>) onRemove;
        synchronized (lock) {
            Map<String, Stored> map = data.computeIfAbsent(owner, k -> new LinkedHashMap<>());
            Stored previous = map.put(key, new Stored(key, value, callback));
            if (previous != null) {
                fireRemove(previous);
            }
        }
    }

    /** Look up the attachment under {@code owner} + {@code key}; empty when absent. */
    public <T> Optional<T> get(Object owner, String key) {
        Objects.requireNonNull(owner, "owner");
        if (key == null) {
            return Optional.empty();
        }
        synchronized (lock) {
            Map<String, Stored> map = data.get(owner);
            if (map == null) {
                return Optional.empty();
            }
            Stored stored = map.get(key);
            return stored == null ? Optional.empty() : Optional.ofNullable((T) stored.value());
        }
    }

    /** Whether an attachment exists under {@code owner} + {@code key}. */
    public boolean has(Object owner, String key) {
        return get(owner, key).isPresent();
    }

    /** Remove the attachment under owner + key, firing its remove callback. */
    @SuppressWarnings("unchecked")
    public <T> T remove(Object owner, String key) {
        Objects.requireNonNull(owner, "owner");
        if (key == null) {
            return null;
        }
        synchronized (lock) {
            Map<String, Stored> map = data.get(owner);
            if (map == null) {
                return null;
            }
            Stored previous = map.remove(key);
            if (map.isEmpty()) {
                data.remove(owner);
            }
            if (previous == null) {
                return null;
            }
            fireRemove(previous);
            return (T) previous.value();
        }
    }

    /** Immutable snapshot of every attachment on {@code owner}, declaration order. */
    public List<Entry> entries(Object owner) {
        Objects.requireNonNull(owner, "owner");
        synchronized (lock) {
            Map<String, Stored> map = data.get(owner);
            if (map == null) {
                return List.of();
            }
            List<Entry> out = new ArrayList<>();
            for (Stored stored : map.values()) {
                out.add(new Entry(stored.key(), stored.value()));
            }
            return Collections.unmodifiableList(out);
        }
    }

    /** Immutable key → value snapshot of the attachments on {@code owner}. */
    public Map<String, Object> snapshot(Object owner) {
        Objects.requireNonNull(owner, "owner");
        synchronized (lock) {
            Map<String, Stored> map = data.get(owner);
            if (map == null) {
                return Map.of();
            }
            Map<String, Object> out = new LinkedHashMap<>();
            map.forEach((k, v) -> out.put(k, v.value()));
            return Collections.unmodifiableMap(out);
        }
    }

    /** Number of attachments on {@code owner}. */
    public int size(Object owner) {
        Objects.requireNonNull(owner, "owner");
        synchronized (lock) {
            Map<String, Stored> map = data.get(owner);
            return map == null ? 0 : map.size();
        }
    }

    /** Number of owners currently holding attachments. */
    public int ownerCount() {
        synchronized (lock) {
            return data.size();
        }
    }

    /** Remove every attachment on {@code owner}, firing each remove callback. */
    public void clear(Object owner) {
        Objects.requireNonNull(owner, "owner");
        synchronized (lock) {
            Map<String, Stored> map = data.remove(owner);
            if (map != null) {
                for (Stored stored : map.values()) {
                    fireRemove(stored);
                }
            }
        }
    }

    /** Register the neutral serializer for an attachment key. */
    public void registerSerializer(String key, AttachmentSerializer<?> serializer) {
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("attachment key must not be blank");
        }
        Objects.requireNonNull(serializer, "serializer");
        synchronized (lock) {
            serializers.put(key, serializer);
        }
    }

    /** The serializer registered for {@code key}, or {@code null} when none is registered. */
    public AttachmentSerializer<?> serializer(String key) {
        synchronized (lock) {
            return key == null ? null : serializers.get(key);
        }
    }

    /** Number of registered serializers (diagnostics / self-test helper). */
    public int serializerCount() {
        synchronized (lock) {
            return serializers.size();
        }
    }

    /** Export every attachment on owner as a neutral serializable snapshot. */
    public Map<String, Object> export(Object owner) {
        Objects.requireNonNull(owner, "owner");
        synchronized (lock) {
            Map<String, Stored> map = data.get(owner);
            if (map == null) {
                return Map.of();
            }
            Map<String, Object> out = new LinkedHashMap<>();
            for (Stored stored : map.values()) {
                AttachmentSerializer<Object> serializer =
                        (AttachmentSerializer<Object>) serializers.get(stored.key());
                Object value = stored.value();
                if (serializer != null) {
                    try {
                        value = serializer.write(value);
                    } catch (Throwable failure) {
                        System.out.println("[Puzzle] family attachment serializer write failed: "
                                + failure);
                        continue;
                    }
                }
                out.put(stored.key(), value);
            }
            return Collections.unmodifiableMap(out);
        }
    }

    /** Restore attachments on owner from a neutral snapshot produced by #export(Object). */
    @SuppressWarnings("unchecked")
    public void importExport(Object owner, Map<String, Object> snapshot) {
        Objects.requireNonNull(owner, "owner");
        if (snapshot == null) {
            return;
        }
        synchronized (lock) {
            for (Map.Entry<String, Object> entry : snapshot.entrySet()) {
                String key = entry.getKey();
                Object payload = entry.getValue();
                AttachmentSerializer<Object> serializer =
                        (AttachmentSerializer<Object>) serializers.get(key);
                Object restored = serializer == null ? payload : serializer.read(payload);
                Map<String, Stored> map =
                        data.computeIfAbsent(owner, k -> new LinkedHashMap<>());
                Stored previous = map.put(key, new Stored(key, restored, null));
                if (previous != null) {
                    fireRemove(previous);
                }
            }
        }
    }

    private void fireRemove(Stored stored) {
        Consumer<Object> callback = stored.onRemove();
        if (callback == null) {
            return;
        }
        try {
            callback.accept(stored.value());
        } catch (Throwable failure) {
            // Attachment callbacks must never break the storage; report and continue.
            System.out.println("[Puzzle] family attachment remove callback failed: " + failure);
        }
    }
}

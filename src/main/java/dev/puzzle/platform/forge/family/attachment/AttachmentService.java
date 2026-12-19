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

/**
 * 平台无关的附件（capability/attachment）底层抽象（重构方案 §3.5 / §4.1，ADR-0003 阶段 E）。
 *
 * <p>按 <b>owner + key</b> 两级挂载附件实例：owner 为被挂载对象（实体、方块实体、物品栈、
 * 关卡等），key 为能力命名标识（ conventionally 形如 {@code modid:capability}）。本服务只负责
 * 归属、键值存储与不可变快照，不绑定任何 Forge / NeoForge / 原版类型，也不做类加载或
 * {@code defineClass}。</p>
 *
 * <p>语义约束：</p>
 * <ul>
 *   <li>线程安全：所有读写都在同一把内部锁内完成，快照返回的是不可变副本；</li>
 *   <li>owner 弱引用持有（{@link WeakHashMap}）：被挂载对象被回收后其附件条目随之清除，
 *       不会长期悬挂内存；</li>
 *   <li>回调可选：挂载时可注册移除回调（替换或显式移除时触发）；回调抛出的异常被隔离，
 *       不破坏后续存储操作；</li>
 *   <li>快照不可变：{@link #entries(Object)} / {@link #snapshot(Object)} 返回只读视图，
 *       调用方无法反向修改内部表。</li>
 * </ul>
 *
 * <p>Forge 侧能力契约（{@code Capability} / {@code ICapabilityProvider} /
 * {@code AttachCapabilitiesEvent}）以本服务为后端；NeoForge attachment 桥后续对齐同一抽象。</p>
 */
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
    private final Object lock = new Object();

    /** Shared global service backing the Forge capability lane. */
    private static final AttachmentService GLOBAL = new AttachmentService();

    public AttachmentService() {
    }

    /** The shared global attachment service. */
    public static AttachmentService global() {
        return GLOBAL;
    }

    /**
     * Attach a value to {@code owner} under {@code key}. Replacing an existing entry fires the
     * previous entry's remove callback. A null/blank key or null value is rejected.
     */
    public <T> void attach(Object owner, String key, T value) {
        attach(owner, key, value, null);
    }

    /**
     * Attach a value with an optional remove callback. The callback is invoked when the entry is
     * replaced, explicitly removed, or the owner's entries are cleared.
     */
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

    /**
     * Remove the attachment under {@code owner} + {@code key}, firing its remove callback.
     *
     * @return the previous value, or {@code null} when absent
     */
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

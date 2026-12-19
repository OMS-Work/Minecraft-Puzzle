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
package dev.puzzle.platform.forge.family.registry;

import dev.puzzle.kernel.spi.RegistryMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * RegistryService 冻结模型骨架（重构方案 §3.3 RegistryService）。
 *
 * <p>Forge 系为 {@link RegistryMode#STAGED} 时序：注册项在注册窗口内暂存，事件批量落地；
 * 冻结后生成不可变快照，窗口外写入直接抛错而不是静默忽略（方案 §3.3：冻结时生成不可变快照；
 * 任何窗口外写入直接抛错）。</p>
 *
 * <p>本波次只实现暂存/冻结/快照契约；{@code DeferredRegister}/{@code RegistryObject} 委托、
 * RegisterEvent 接线在后续波次接入。</p>
 *
 * @param <T> registered value type
 */
public final class RegistryService<T> {

    /** One staged registration. */
    public record Entry(String registryKey, String id, Object value) {
        public Entry {
            Objects.requireNonNull(registryKey, "registryKey");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(value, "value");
        }
    }

    private final RegistryMode mode;
    private final Map<String, Entry> entries = new LinkedHashMap<>();
    private List<Entry> snapshot;
    private boolean frozen;

    public RegistryService(RegistryMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    /** Registry timing contract of this service (STAGED for the Forge family). */
    public RegistryMode mode() {
        return mode;
    }

    /** Stage a registration during the open registration window. */
    public synchronized void register(String registryKey, String id, T value) {
        if (frozen) {
            throw new IllegalStateException("registry is frozen; registration is closed");
        }
        entries.put(registryKey + "#" + id, new Entry(registryKey, id, value));
    }

    /** Freeze the registry window and publish an immutable snapshot. Idempotent. */
    public synchronized void freeze() {
        if (!frozen) {
            snapshot = Collections.unmodifiableList(new ArrayList<>(entries.values()));
            frozen = true;
        }
    }

    public synchronized boolean isFrozen() {
        return frozen;
    }

    /** Immutable snapshot; empty until frozen. */
    public synchronized List<Entry> snapshot() {
        return frozen ? snapshot : List.of();
    }

    /** Look up a staged registration by registry key and id. */
    public synchronized Optional<Entry> lookup(String registryKey, String id) {
        return Optional.ofNullable(entries.get(registryKey + "#" + id));
    }

    /** Number of staged registrations. */
    public synchronized int size() {
        return entries.size();
    }
}

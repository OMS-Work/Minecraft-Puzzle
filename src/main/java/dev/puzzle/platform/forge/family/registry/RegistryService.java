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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/**
 * RegistryService 冻结模型（重构方案 §3.3 RegistryService，P4 阶段 D 落地）。
 *
 * <p>Forge 系为 {@link RegistryMode#STAGED} 时序：注册项在注册窗口内暂存（值或延迟工厂），
 * 随后由平台事件（RegisterEvent）驱动按注册表批量落地到真实注册表，最后 {@link #freeze()}
 * 关闭窗口、落地剩余条目并生成不可变快照。窗口关闭或冻结后的任何写入（{@link #register} /
 * {@link #stage}）以及冻结后的落地调用（{@link #land} / {@link #landAll}）都直接抛
 * {@link IllegalStateException}，而不是静默忽略。</p>
 *
 * <p>本类位于共享内核 {@code platform-forge-family}，保持零平台/原版编译期依赖：真正把条目写入
 * 原版注册表的动作通过 {@link LandingHandler} 回调由 forge-shim 桥接注入。</p>
 *
 * <p>语义约定：</p>
 * <ul>
 *   <li>重复 key（registryKey + id）保持 first-wins：后到的注册被忽略（{@link #stage} 返回
 *       {@code false}），先到的暂存值/工厂保留；</li>
 *   <li>{@link #register} 暂存已构造的值，可立即经 {@link #lookup} 查到；{@link #stage}
 *       暂存延迟工厂，工厂只在落地（或冻结兜底落地）时求值一次并缓存结果；</li>
 *   <li>{@link #freeze()} 幂等：第二次调用不改变快照、不重新落地；</li>
 *   <li>所有公开方法线程安全（同步）。</li>
 * </ul>
 *
 * @param <T> registered value type
 */
public final class RegistryService<T> {

    /** One staged/landed registration with a resolved value. */
    public record Entry(String registryKey, String id, Object value) {
        public Entry {
            Objects.requireNonNull(registryKey, "registryKey");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(value, "value");
        }
    }

    /**
     * Platform landing callback: writes one resolved entry into the real registry and returns the
     * value actually accepted there (which may be a pre-existing value when the platform keeps the
     * first registration). Implementations live in the platform adapter / shim bridge, never here.
     */
    @FunctionalInterface
    public interface LandingHandler<T> {
        T land(String registryKey, String id, T value);
    }

    /** A recorded resolution or landing failure (entry stays unlanded and is retried on next land). */
    public record Failure(String registryKey, String id, String stage, Throwable cause) {
        public Failure {
            Objects.requireNonNull(registryKey, "registryKey");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(stage, "stage");
            Objects.requireNonNull(cause, "cause");
        }
    }

    private static final class Slot<T> {
        final String registryKey;
        final String id;
        final Supplier<? extends T> factory;
        final boolean direct;
        T value;
        boolean resolved;
        boolean landed;

        Slot(String registryKey, String id, Supplier<? extends T> factory, boolean direct) {
            this.registryKey = registryKey;
            this.id = id;
            this.factory = factory;
            this.direct = direct;
        }

        String key() {
            return RegistryService.key(registryKey, id);
        }

        /** Visible to lookups: direct values immediately; deferred values only once landed. */
        boolean visible() {
            return resolved && value != null && (direct || landed);
        }
    }

    private final RegistryMode mode;
    private final Map<String, Slot<T>> slots = new LinkedHashMap<>();
    private final Map<String, Failure> failures = new LinkedHashMap<>();
    private LandingHandler<T> landingHandler;
    private Runnable freezeListener;
    private boolean windowClosed;
    private boolean frozen;
    private List<Entry> frozenSnapshot;

    public RegistryService(RegistryMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    private static String key(String registryKey, String id) {
        return registryKey + "#" + id;
    }

    /** Registry timing contract of this service (STAGED for the Forge family). */
    public RegistryMode mode() {
        return mode;
    }

    /**
     * Stage an already-materialised registration during the open registration window. Duplicate
     * (registryKey, id) pairs keep the first staged value.
     *
     * @throws IllegalStateException when the registration window is closed or the registry is frozen
     */
    public synchronized void register(String registryKey, String id, T value) {
        Objects.requireNonNull(registryKey, "registryKey");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(value, "value");
        ensureWritable(registryKey, id);
        String key = key(registryKey, id);
        if (slots.containsKey(key)) {
            return; // first-wins
        }
        Slot<T> slot = new Slot<>(registryKey, id, () -> value, true);
        slot.value = value;
        slot.resolved = true;
        slots.put(key, slot);
    }

    /**
     * Stage a deferred registration whose value is materialised by {@code factory} at landing
     * time. Duplicate (registryKey, id) pairs keep the first staged entry (first-wins).
     *
     * @return {@code true} when the entry was newly staged, {@code false} for a duplicate key
     * @throws IllegalStateException when the registration window is closed or the registry is frozen
     */
    public synchronized boolean stage(String registryKey, String id, Supplier<? extends T> factory) {
        Objects.requireNonNull(registryKey, "registryKey");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(factory, "factory");
        ensureWritable(registryKey, id);
        String key = key(registryKey, id);
        if (slots.containsKey(key)) {
            return false; // first-wins
        }
        slots.put(key, new Slot<>(registryKey, id, factory, false));
        return true;
    }

    private void ensureWritable(String registryKey, String id) {
        if (frozen) {
            throw new IllegalStateException("registry is frozen; registration is closed ("
                    + registryKey + "#" + id + ")");
        }
        if (windowClosed) {
            throw new IllegalStateException("registration window is closed ("
                    + registryKey + "#" + id + ")");
        }
    }

    /** Close the registration window without freezing: further writes throw until freeze. Idempotent. */
    public synchronized void closeWindow() {
        if (!frozen) {
            windowClosed = true;
        }
    }

    /** Whether the registration window currently accepts staging ({@code register}/{@code stage}). */
    public synchronized boolean isWindowOpen() {
        return !frozen && !windowClosed;
    }

    /** Whether the window was explicitly closed (or the registry is frozen). */
    public synchronized boolean isWindowClosed() {
        return windowClosed || frozen;
    }

    /** Install/clear the optional platform landing callback. */
    public synchronized void setLandingHandler(LandingHandler<T> handler) {
        this.landingHandler = handler;
    }

    public synchronized LandingHandler<T> landingHandler() {
        return landingHandler;
    }

    /** Install/clear an optional callback run once when {@link #freeze()} publishes the snapshot. */
    public synchronized void setFreezeListener(Runnable listener) {
        this.freezeListener = listener;
    }

    /**
     * Land every unlanded staged entry of one registry through the landing handler (resolving
     * deferred factories at this moment). Failures are recorded in {@link #failures()} and leave
     * the entry unlanded for a later retry; other entries of the batch still land.
     *
     * @return number of entries landed by this call
     * @throws IllegalStateException when the registry is already frozen
     */
    public synchronized int land(String registryKey) {
        Objects.requireNonNull(registryKey, "registryKey");
        if (frozen) {
            throw new IllegalStateException("registry is frozen; landing is closed (" + registryKey + ")");
        }
        int landed = 0;
        for (Slot<T> slot : new ArrayList<>(slots.values())) {
            if (!slot.registryKey.equals(registryKey) || slot.landed) {
                continue;
            }
            if (landSlot(slot)) {
                landed++;
            }
        }
        return landed;
    }

    /**
     * Land every unlanded staged entry across all registry keys, in declaration order.
     *
     * @return number of entries landed by this call
     * @throws IllegalStateException when the registry is already frozen
     */
    public synchronized int landAll() {
        if (frozen) {
            throw new IllegalStateException("registry is frozen; landing is closed");
        }
        int landed = 0;
        for (Slot<T> slot : new ArrayList<>(slots.values())) {
            if (!slot.landed && landSlot(slot)) {
                landed++;
            }
        }
        return landed;
    }

    private boolean landSlot(Slot<T> slot) {
        T value;
        if (slot.resolved) {
            value = slot.value;
        } else {
            try {
                value = slot.factory.get();
            } catch (Throwable failure) {
                recordFailure(slot, "resolve", failure);
                return false;
            }
            if (value == null) {
                recordFailure(slot, "resolve", new NullPointerException(
                        "deferred supplier returned null for " + slot.registryKey + "#" + slot.id));
                return false;
            }
            slot.value = value;
            slot.resolved = true;
        }
        LandingHandler<T> handler = landingHandler;
        if (handler != null) {
            T accepted;
            try {
                accepted = handler.land(slot.registryKey, slot.id, value);
            } catch (Throwable failure) {
                recordFailure(slot, "land", failure);
                return false;
            }
            if (accepted != null) {
                slot.value = accepted; // platform may keep an existing first registration
            }
        }
        slot.landed = true;
        failures.remove(slot.key());
        return true;
    }

    private void recordFailure(Slot<T> slot, String stage, Throwable cause) {
        failures.put(slot.key(), new Failure(slot.registryKey, slot.id, stage, cause));
    }

    /**
     * Freeze the registry window and publish an immutable snapshot. Lands any still-unlanded
     * entries first (best effort: failures are recorded, never thrown). Idempotent: further calls
     * do not re-land entries and keep the same snapshot.
     */
    public synchronized void freeze() {
        if (frozen) {
            return;
        }
        windowClosed = true;
        for (Slot<T> slot : new ArrayList<>(slots.values())) {
            if (!slot.landed) {
                landSlot(slot);
            }
        }
        List<Entry> entries = new ArrayList<>();
        for (Slot<T> slot : slots.values()) {
            if (slot.landed && slot.resolved && slot.value != null) {
                entries.add(new Entry(slot.registryKey, slot.id, slot.value));
            }
        }
        frozenSnapshot = Collections.unmodifiableList(entries);
        frozen = true;
        Runnable listener = freezeListener;
        if (listener != null) {
            try {
                listener.run();
            } catch (Throwable failure) {
                failures.put("<freeze-listener>", new Failure("<freeze>", "<listener>", "freeze", failure));
            }
        }
    }

    public synchronized boolean isFrozen() {
        return frozen;
    }

    /** Immutable snapshot of resolved entries; empty until frozen. */
    public synchronized List<Entry> snapshot() {
        return frozen ? frozenSnapshot : List.of();
    }

    /**
     * Look up a registration with a resolved value by registry key and id. Deferred entries are
     * visible here once landed (or once their value was supplied via {@link #register}).
     */
    public synchronized Optional<Entry> lookup(String registryKey, String id) {
        Slot<T> slot = slots.get(key(registryKey, id));
        if (slot == null || !slot.visible()) {
            return Optional.empty();
        }
        return Optional.of(new Entry(slot.registryKey, slot.id, slot.value));
    }

    /** Resolved value for a registration, if already visible (direct value or landed deferred value). */
    public synchronized Optional<T> value(String registryKey, String id) {
        Slot<T> slot = slots.get(key(registryKey, id));
        if (slot == null || !slot.visible()) {
            return Optional.empty();
        }
        return Optional.of(slot.value);
    }

    /** Whether a visible registration exists for (registryKey, id). */
    public synchronized boolean isPresent(String registryKey, String id) {
        Slot<T> slot = slots.get(key(registryKey, id));
        return slot != null && slot.visible();
    }

    /** Whether (registryKey, id) was staged at all (even if its deferred value is not resolved yet). */
    public synchronized boolean isStaged(String registryKey, String id) {
        return slots.containsKey(key(registryKey, id));
    }

    /** Whether (registryKey, id) was landed through the landing path (with or without a handler). */
    public synchronized boolean isLanded(String registryKey, String id) {
        Slot<T> slot = slots.get(key(registryKey, id));
        return slot != null && slot.landed;
    }

    /** Immutable per-registry view of resolved entries, in declaration order. */
    public synchronized List<Entry> view(String registryKey) {
        Objects.requireNonNull(registryKey, "registryKey");
        List<Entry> entries = new ArrayList<>();
        for (Slot<T> slot : slots.values()) {
            if (slot.registryKey.equals(registryKey) && slot.visible()) {
                entries.add(new Entry(slot.registryKey, slot.id, slot.value));
            }
        }
        return Collections.unmodifiableList(entries);
    }

    /** Registry keys seen so far, in declaration order. */
    public synchronized Set<String> registryKeys() {
        Set<String> keys = new LinkedHashSet<>();
        for (Slot<T> slot : slots.values()) {
            keys.add(slot.registryKey);
        }
        return Collections.unmodifiableSet(keys);
    }

    /** Number of staged registrations across all registries. */
    public synchronized int size() {
        return slots.size();
    }

    /** Number of staged registrations for one registry key. */
    public synchronized int size(String registryKey) {
        int count = 0;
        for (Slot<T> slot : slots.values()) {
            if (slot.registryKey.equals(registryKey)) {
                count++;
            }
        }
        return count;
    }

    /** Number of resolved registrations. */
    public synchronized int resolvedCount() {
        int count = 0;
        for (Slot<T> slot : slots.values()) {
            if (slot.resolved && slot.value != null) {
                count++;
            }
        }
        return count;
    }

    /** Number of entries landed through the landing path. */
    public synchronized int landedCount() {
        int count = 0;
        for (Slot<T> slot : slots.values()) {
            if (slot.landed) {
                count++;
            }
        }
        return count;
    }

    /** Unresolved/unlanded failures recorded so far, in declaration order. */
    public synchronized List<Failure> failures() {
        return List.copyOf(failures.values());
    }
}
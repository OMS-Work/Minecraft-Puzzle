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

/** RegistryService 冻结模型（重构方案 §3.3 RegistryService，P4 阶段 D 落地）。 */
public final class RegistryService<T> {

    /** One staged/landed registration with a resolved value. */
    public record Entry(String registryKey, String id, Object value) {
        public Entry {
            Objects.requireNonNull(registryKey, "registryKey");
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(value, "value");
        }
    }

    /** Platform landing callback: writes one resolved entry into the real registry and returns the value actually accepted there (which may be a pre-existing value when the platform keeps the first registration). */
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

    /** Stage an already-materialised registration during the open registration window. */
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

    /** Stage a deferred registration whose value is materialised by factory at landing time. */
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

    /** Land every unlanded staged entry of one registry through the landing handler (resolving deferred factories at this moment). */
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

    /** Land every unlanded staged entry across all registry keys, in declaration order. */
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

    /** Freeze the registry window and publish an immutable snapshot. */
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

    /** Look up a registration with a resolved value by registry key and id. */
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
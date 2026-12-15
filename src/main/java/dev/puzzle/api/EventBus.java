/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Deliberately tiny: type-keyed listeners, synchronous dispatch, isolation on failure. */
public final class EventBus {

    private final Map<Class<?>, List<Consumer<?>>> listeners = new ConcurrentHashMap<>();

    public <T> void register(Class<T> type, Consumer<T> listener) {
        listeners.computeIfAbsent(type, k -> new ArrayList<>()).add(listener);
    }

    @SuppressWarnings("unchecked")
    public <T> void post(T event) {
        for (Consumer<?> consumer : listeners.getOrDefault(event.getClass(), List.of())) {
            try {
                ((Consumer<T>) consumer).accept(event);
            } catch (Throwable t) {
                Puzzle.getLoader().log("listener for " + event.getClass().getSimpleName()
                        + " failed: " + t);
            }
        }
    }
}

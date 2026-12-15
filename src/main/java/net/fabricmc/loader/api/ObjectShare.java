/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.api;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Minimal ObjectShare: a thread-safe map used by mods for cross-mod hooks. */
public final class ObjectShare {

    private final Map<String, Object> values = new ConcurrentHashMap<>();

    public Optional<Object> get(String key) {
        return Optional.ofNullable(values.get(key));
    }

    public void put(String key, Object value) {
        values.put(key, value);
    }

    public void remove(String key) {
        values.remove(key);
    }

    public Map<String, Object> asMap() {
        return values;
    }
}

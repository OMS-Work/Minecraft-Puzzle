/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel.spi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of platform adapters visible to the kernel. Adapters register themselves when the
 * adapter table is built; mixed packs (Fabric + Forge + NeoForge in one run) simply register more
 * than one adapter, which is why the active platform string may be a {@code +}-joined list.
 */
public final class PlatformAdapters {

    private static final Map<String, PlatformAdapter> REGISTERED = new ConcurrentHashMap<>();

    private PlatformAdapters() {
    }

    public static void register(PlatformAdapter adapter) {
        if (adapter == null || adapter.id() == null || adapter.id().isEmpty()) {
            return;
        }
        REGISTERED.put(adapter.id(), adapter);
    }

    public static Optional<PlatformAdapter> byId(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(REGISTERED.get(id));
    }

    public static List<PlatformAdapter> all() {
        List<PlatformAdapter> list = new ArrayList<>(REGISTERED.values());
        list.sort((a, b) -> a.id().compareTo(b.id()));
        return Collections.unmodifiableList(list);
    }

    /** Platform ids active in this JVM, as published by the bootstrapper in {@code puzzle.platform}. */
    public static String currentPlatform() {
        String value = System.getProperty("puzzle.platform");
        return value == null || value.isEmpty() ? "unknown" : value;
    }
}
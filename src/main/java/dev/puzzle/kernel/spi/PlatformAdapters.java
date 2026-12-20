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

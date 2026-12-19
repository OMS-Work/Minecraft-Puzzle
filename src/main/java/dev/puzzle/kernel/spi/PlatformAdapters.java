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

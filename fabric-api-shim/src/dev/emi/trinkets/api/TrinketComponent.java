/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.emi.trinkets.api;

import java.util.Map;
import java.util.Optional;

/** Per-entity view of equipped trinkets. */
public interface TrinketComponent {
    default Map<String, Map<String, TrinketInventory>> getInventory() {
        return Map.of();
    }

    default Optional<SlotReference> getSlot(String group, String name) {
        return Optional.empty();
    }
}

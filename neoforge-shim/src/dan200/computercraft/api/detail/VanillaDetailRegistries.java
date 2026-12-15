/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dan200.computercraft.api.detail;

import java.util.Map;

/** Built-in ComputerCraft detail registries. */
public final class VanillaDetailRegistries {

    public static final DetailRegistry<Object> ITEM_STACK = object -> Map.of();
    public static final DetailRegistry<Object> BLOCK = object -> Map.of();

    private VanillaDetailRegistries() {
    }
}

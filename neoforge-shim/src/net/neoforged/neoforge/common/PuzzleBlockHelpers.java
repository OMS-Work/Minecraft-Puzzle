/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import java.util.function.Supplier;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/** Runtime helpers for NeoForge members we inject into vanilla classes. */
public final class PuzzleBlockHelpers {

    private PuzzleBlockHelpers() {
    }

    /**
     * NeoForge's {@code lootFrom(Supplier<LootTable>)} keeps the supplier; vanilla stores a resource
     * key and loot tables are a dynamic registry that is not loaded during block registration.
     * We keep the call shape working and leave the drop table at its default (blocks still drop
     * themselves). A follow-up can bind the supplier once a server-level registry exists.
     */
    public static ResourceKey<LootTable> lootKey(Supplier<?> supplier) {
        return null;
    }
}

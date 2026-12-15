/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries.datamaps.builtin;

import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/** Built-in data map types. */
public final class NeoForgeDataMaps {

    public static final DataMapType<Block, ?> OXIDIZABLES = new DataMapType<>();
    public static final DataMapType<Block, ?> WAXABLES = new DataMapType<>();
    public static final DataMapType<Block, ?> STRIPPABLES = new DataMapType<>();
    public static final DataMapType<net.minecraft.world.level.ItemLike, ?> FURNACE_FUELS =
            new DataMapType<>();
    public static final DataMapType<net.minecraft.world.level.ItemLike, ?> COMPOSTABLES =
            new DataMapType<>();
    public static final DataMapType<Block, ?> FLATTENABLES = new DataMapType<>();

    private NeoForgeDataMaps() {
    }
}

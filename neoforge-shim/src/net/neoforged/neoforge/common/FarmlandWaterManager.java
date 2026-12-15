/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;

/** Tracks water sources that keep farmland hydrated beyond the vanilla radius. */
public final class FarmlandWaterManager {

    private FarmlandWaterManager() {
    }

    public static boolean hasBlockWaterTicket(LevelReader level, BlockPos pos) {
        return false;
    }
}

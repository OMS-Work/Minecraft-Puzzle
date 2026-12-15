/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries.datamaps.builtin;

import net.minecraft.world.level.block.Block;

/** Data-map value pointing at the next oxidation stage of a block. */
public record Oxidizable(Block nextOxidationStage) {
}

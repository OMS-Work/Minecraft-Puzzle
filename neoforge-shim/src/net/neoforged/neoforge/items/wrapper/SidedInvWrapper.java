/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.items.wrapper;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;

/** Wraps a vanilla WorldlyContainer for one side as a NeoForge IItemHandler. */
public class SidedInvWrapper {

    private final WorldlyContainer container;
    private final Direction side;

    public SidedInvWrapper(WorldlyContainer container, Direction side) {
        this.container = container;
        this.side = side;
    }

    public WorldlyContainer getContainer() {
        return container;
    }

    public Direction getSide() {
        return side;
    }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.items.wrapper;

import net.minecraft.world.Container;

/** Wraps a vanilla Container as a NeoForge IItemHandler. */
public class InvWrapper {

    private final Container container;

    public InvWrapper(Container container) {
        this.container = container;
    }

    public Container getContainer() {
        return container;
    }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.fluids.capability;

import net.minecraft.world.item.ItemStack;

/** Item-backed fluid handler. */
public interface IFluidHandlerItem extends IFluidHandler {

    ItemStack getContainer();
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.fluids.capability.wrappers;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/** Fluid handler view over a bucket item stack. */
public class FluidBucketWrapper {

    protected final ItemStack container;

    public FluidBucketWrapper(ItemStack container) {
        this.container = container;
    }

    public FluidStack getFluid() {
        return FluidStack.EMPTY;
    }

    public boolean canFillFluidType(FluidStack fluid) {
        return false;
    }

    protected void setFluid(FluidStack fluid) {
    }
}

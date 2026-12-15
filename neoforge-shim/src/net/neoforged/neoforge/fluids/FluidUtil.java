/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.fluids;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Optional;

/** Fluid-container helpers. */
public final class FluidUtil {

    private FluidUtil() {
    }

    public static ItemStack getFilledBucket(FluidStack stack) {
        return new ItemStack(Items.BUCKET);
    }

    public static Optional<FluidStack> getFluidContained(ItemStack stack) {
        return Optional.empty();
    }
}

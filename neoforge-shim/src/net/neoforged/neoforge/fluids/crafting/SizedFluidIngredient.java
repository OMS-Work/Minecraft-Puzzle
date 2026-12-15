/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.fluids.crafting;

import net.neoforged.neoforge.fluids.FluidStack;

/** Fluid ingredient with an amount. */
public class SizedFluidIngredient {

    public static final com.mojang.serialization.Codec<SizedFluidIngredient> NESTED_CODEC =
            com.mojang.serialization.Codec.INT.xmap(
                    value -> new SizedFluidIngredient(FluidIngredient.EMPTY, 1),
                    ingredient -> 0);

    private final FluidIngredient ingredient;
    private final int amount;

    public SizedFluidIngredient(FluidIngredient ingredient, int amount) {
        this.ingredient = ingredient;
        this.amount = amount;
    }

    public SizedFluidIngredient(Object ingredient, int amount) {
        this.ingredient = ingredient instanceof FluidIngredient fluid ? fluid : FluidIngredient.EMPTY;
        this.amount = amount;
    }

    public FluidIngredient ingredient() {
        return ingredient;
    }

    public FluidIngredient getFluid() {
        return ingredient;
    }

    public int amount() {
        return amount;
    }

    public int getAmount() {
        return amount;
    }

    public boolean test(FluidStack stack) {
        return ingredient == null || ingredient.test(stack);
    }
}

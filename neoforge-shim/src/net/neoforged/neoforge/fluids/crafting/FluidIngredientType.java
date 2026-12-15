/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.fluids.crafting;

/** Fluid ingredient type descriptor. */
public class FluidIngredientType<T extends FluidIngredient> {

    private final String name;

    public FluidIngredientType(String name) {
        this.name = name;
    }

    public FluidIngredientType() {
        this("empty");
    }

    public String getName() {
        return name;
    }
}

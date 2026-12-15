/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.fluids.crafting;

import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.util.NeoForgeExtraCodecs;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** Union of several fluid ingredients. */
public final class CompoundFluidIngredient extends FluidIngredient {
    public static final MapCodec<CompoundFluidIngredient> CODEC = NeoForgeExtraCodecs.aliasedFieldOf(
            FluidIngredient.LIST_CODEC_NON_EMPTY, "children", "ingredients")
            .xmap(CompoundFluidIngredient::new, CompoundFluidIngredient::children);

    private final List<FluidIngredient> children;

    public CompoundFluidIngredient(List<? extends FluidIngredient> children) {
        if (children.isEmpty()) {
            throw new IllegalArgumentException("Compound fluid ingredient must have at least one child");
        }
        this.children = List.copyOf(children);
    }

    public static FluidIngredient of(FluidIngredient... children) {
        return of(Arrays.stream(children));
    }

    public static FluidIngredient of(List<FluidIngredient> children) {
        return of(children.stream());
    }

    public static FluidIngredient of(Stream<FluidIngredient> children) {
        List<FluidIngredient> list = children.toList();
        if (list.isEmpty()) {
            return FluidIngredient.empty();
        }
        if (list.size() == 1) {
            return list.get(0);
        }
        return new CompoundFluidIngredient(list);
    }

    @Override
    public Stream<FluidStack> generateStacks() {
        return children.stream().flatMap(FluidIngredient::generateStacks);
    }

    @Override
    public boolean test(FluidStack stack) {
        for (FluidIngredient child : children) {
            if (child.test(stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isSimple() {
        for (FluidIngredient child : children) {
            if (!child.isSimple()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public FluidIngredientType<?> getType() {
        return NeoForgeMod.COMPOUND_FLUID_INGREDIENT_TYPE.get();
    }

    @Override
    public int hashCode() {
        return Objects.hash(children);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof CompoundFluidIngredient ingredient && children.equals(ingredient.children);
    }

    public List<FluidIngredient> children() {
        return children;
    }
}

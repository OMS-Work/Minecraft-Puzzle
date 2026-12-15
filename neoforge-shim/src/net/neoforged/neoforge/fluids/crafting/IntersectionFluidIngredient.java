/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.fluids.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** Fluid ingredient matching all children. */
public final class IntersectionFluidIngredient extends FluidIngredient {
    public static final MapCodec<IntersectionFluidIngredient> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    FluidIngredient.LIST_CODEC_NON_EMPTY.fieldOf("children")
                            .forGetter(IntersectionFluidIngredient::children)
            ).apply(instance, IntersectionFluidIngredient::new));

    private final List<FluidIngredient> children;

    public IntersectionFluidIngredient(List<FluidIngredient> children) {
        if (children.isEmpty()) {
            throw new IllegalArgumentException(
                    "Cannot create an IntersectionFluidIngredient with no children, use FluidIngredient.of() to create an empty ingredient");
        }
        this.children = List.copyOf(children);
    }

    public static FluidIngredient of(FluidIngredient... children) {
        if (children.length == 0) {
            throw new IllegalArgumentException(
                    "Cannot create an IntersectionFluidIngredient with no children, use FluidIngredient.of() to create an empty ingredient");
        }
        if (children.length == 1) {
            return children[0];
        }
        return new IntersectionFluidIngredient(Arrays.asList(children));
    }

    @Override
    public boolean test(FluidStack stack) {
        for (FluidIngredient child : children) {
            if (!child.test(stack)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Stream<FluidStack> generateStacks() {
        return children.get(0).generateStacks().filter(this::test);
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
        return NeoForgeMod.INTERSECTION_FLUID_INGREDIENT_TYPE.get();
    }

    public List<FluidIngredient> children() {
        return children;
    }

    @Override
    public int hashCode() {
        return Objects.hash(children);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof IntersectionFluidIngredient ingredient && children.equals(ingredient.children);
    }
}

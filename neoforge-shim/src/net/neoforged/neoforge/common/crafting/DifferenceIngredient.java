/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.crafting;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.NeoForgeMod;

import java.util.Arrays;
import java.util.stream.Stream;

public record DifferenceIngredient(Ingredient base, Ingredient subtracted) implements ICustomIngredient {
    public static final MapCodec<DifferenceIngredient> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("base").forGetter(DifferenceIngredient::base),
            Ingredient.CODEC.fieldOf("subtracted").forGetter(DifferenceIngredient::subtracted)
    ).apply(i, DifferenceIngredient::new));

    public static Ingredient of(Ingredient base, Ingredient subtracted) {
        return new DifferenceIngredient(base, subtracted).toVanilla();
    }

    @Override
    public boolean test(ItemStack stack) {
        return base.test(stack) && !subtracted.test(stack);
    }

    @Override
    public Stream<ItemStack> getItems() {
        return Arrays.stream(base.getItems()).filter(subtracted.negate());
    }

    @Override
    public boolean isSimple() {
        return IngredientBridge.access(base).isSimple() && IngredientBridge.access(subtracted).isSimple();
    }

    @Override
    public IngredientType<?> getType() {
        return NeoForgeMod.DIFFERENCE_INGREDIENT_TYPE.get();
    }
}

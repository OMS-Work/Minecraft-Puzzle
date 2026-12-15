/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.crafting;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.util.NeoForgeExtraCodecs;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

public record CompoundIngredient(List<Ingredient> children) implements ICustomIngredient {
    public static final MapCodec<CompoundIngredient> CODEC = NeoForgeExtraCodecs.aliasedFieldOf(
                    ExtraCodecs.nonEmptyList(Ingredient.CODEC_NONEMPTY.listOf()), "children", "ingredients")
            .xmap(CompoundIngredient::new, CompoundIngredient::children);

    public CompoundIngredient {
        if (children.isEmpty()) {
            throw new IllegalArgumentException("Compound ingredient must have at least one child");
        }
    }

    public static Ingredient of(Ingredient... children) {
        return switch (children.length) {
            case 0 -> Ingredient.EMPTY;
            case 1 -> children[0];
            default -> new CompoundIngredient(Arrays.asList(children)).toVanilla();
        };
    }

    @Override
    public boolean test(ItemStack stack) {
        return children.stream().anyMatch(child -> child.test(stack));
    }

    @Override
    public Stream<ItemStack> getItems() {
        return children.stream().flatMap(child -> Arrays.stream(child.getItems()));
    }

    @Override
    public boolean isSimple() {
        return children.stream().allMatch(child -> IngredientBridge.access(child).isSimple());
    }

    @Override
    public IngredientType<?> getType() {
        return NeoForgeMod.COMPOUND_INGREDIENT_TYPE.get();
    }
}

/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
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

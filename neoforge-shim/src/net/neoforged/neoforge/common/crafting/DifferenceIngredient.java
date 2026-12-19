/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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

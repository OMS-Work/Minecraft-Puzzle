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
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.NeoForgeMod;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

public record IntersectionIngredient(List<Ingredient> children) implements ICustomIngredient {
    public static final MapCodec<IntersectionIngredient> CODEC = ExtraCodecs.nonEmptyList(
            Ingredient.CODEC_NONEMPTY.listOf()).fieldOf("children")
            .xmap(IntersectionIngredient::new, IntersectionIngredient::children);

    public IntersectionIngredient {
        if (children.isEmpty()) {
            throw new IllegalArgumentException(
                    "Cannot create an IntersectionIngredient with no children, use Ingredient.of() to create an empty ingredient");
        }
    }

    public static Ingredient of(Ingredient... children) {
        return switch (children.length) {
            case 0 -> throw new IllegalArgumentException(
                    "Cannot create an IntersectionIngredient with no children, use Ingredient.of() to create an empty ingredient");
            case 1 -> children[0];
            default -> new IntersectionIngredient(Arrays.asList(children)).toVanilla();
        };
    }

    @Override
    public boolean test(ItemStack stack) {
        return children.stream().allMatch(child -> child.test(stack));
    }

    @Override
    public Stream<ItemStack> getItems() {
        return children.stream().flatMap(child -> Arrays.stream(child.getItems())).filter(this::test);
    }

    @Override
    public boolean isSimple() {
        return children.stream().allMatch(child -> IngredientBridge.access(child).isSimple());
    }

    @Override
    public IngredientType<?> getType() {
        return NeoForgeMod.INTERSECTION_INGREDIENT_TYPE.get();
    }
}

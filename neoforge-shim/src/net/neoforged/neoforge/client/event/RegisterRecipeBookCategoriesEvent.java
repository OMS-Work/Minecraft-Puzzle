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
package net.neoforged.neoforge.client.event;

import java.util.List;
import net.minecraft.client.RecipeBookCategories;
import net.minecraft.world.inventory.RecipeBookType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Allows registering recipe book categories on the mod event bus (client). */
public class RegisterRecipeBookCategoriesEvent extends Event implements IModBusEvent {
    public void registerBookCategories(RecipeBookType recipeBookType, List<RecipeBookCategories> categories) {
    }
    public void registerAggregateCategory(RecipeBookCategories category, List<RecipeBookCategories> others) {
    }

    public void registerRecipeCategoryFinder(net.minecraft.world.item.crafting.RecipeType<?> recipeType,
                                             java.util.function.Function<net.minecraft.world.item.crafting.RecipeHolder<?>, RecipeBookCategories> finder) {
    }
}

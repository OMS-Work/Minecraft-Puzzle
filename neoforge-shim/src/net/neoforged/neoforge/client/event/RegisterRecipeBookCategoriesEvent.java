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

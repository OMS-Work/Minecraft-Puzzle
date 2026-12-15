/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

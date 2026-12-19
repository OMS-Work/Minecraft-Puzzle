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

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

/** Runtime helper backing the NeoForge {@code RecipeType.simple(ResourceLocation)} compat patch. */
public final class RecipeTypeBridge {

    private RecipeTypeBridge() {
    }

    public static RecipeType<Recipe<?>> simple(ResourceLocation location) {
        return Registry.register(BuiltInRegistries.RECIPE_TYPE, location, new RecipeType<Recipe<?>>() {
            @Override
            public String toString() {
                return location.toString();
            }
        });
    }
}

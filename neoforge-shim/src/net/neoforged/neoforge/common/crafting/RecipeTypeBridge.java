/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.crafting;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Runtime helper backing the NeoForge {@code RecipeType.simple(ResourceLocation)} compat patch.
 * NeoForge registers a recipe type under a full mod-namespaced {@link ResourceLocation}; vanilla's
 * {@code RecipeType.register(String)} only accepts a bare path (it calls
 * {@code ResourceLocation.withDefaultNamespace}, which rejects a {@code namespace:path} string). This
 * bridge lives in a NeoForge namespace so it loads on the game classloader (where vanilla
 * {@code net.minecraft.*} classes resolve), and registers directly under the given location.
 */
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

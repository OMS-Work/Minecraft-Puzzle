/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import net.minecraft.resources.ResourceLocation;

/** Stores NeoForge's extra flower pot plants keyed by id (vanilla keeps its own block map). */
public final class PuzzleFlowerPotPlants {

    private static final Map<ResourceLocation, Supplier<?>> PLANTS = new ConcurrentHashMap<>();

    private PuzzleFlowerPotPlants() {
    }

    public static void addPlant(ResourceLocation id, Supplier<?> plant) {
        if (id != null && plant != null) {
            PLANTS.put(id, plant);
        }
    }

    public static Supplier<?> getPlant(ResourceLocation id) {
        return PLANTS.get(id);
    }
}

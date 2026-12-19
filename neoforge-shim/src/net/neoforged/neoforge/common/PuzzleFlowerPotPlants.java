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

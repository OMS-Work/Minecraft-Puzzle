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

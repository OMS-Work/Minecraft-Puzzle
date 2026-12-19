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
package net.neoforged.neoforge.fluids;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.Entity;

/** Backing state for NeoForge's per-entity fluid height API added to {@code Entity}. */
public final class FluidHeightHelper {
    private static final Map<Entity, Map<FluidType, Double>> HEIGHTS = new WeakHashMap<>();

    private FluidHeightHelper() {
    }

    public static void setFluidTypeHeight(Entity entity, FluidType type, double height) {
        Map<FluidType, Double> map = HEIGHTS.computeIfAbsent(entity, e -> new HashMap<>());
        if (height <= 0) {
            map.remove(type);
            if (map.isEmpty()) {
                HEIGHTS.remove(entity);
            }
        } else {
            map.put(type, height);
        }
    }

    public static double getFluidTypeHeight(Entity entity, FluidType type) {
        Map<FluidType, Double> map = HEIGHTS.get(entity);
        return map == null ? 0.0 : map.getOrDefault(type, 0.0);
    }

    public static boolean isInFluidType(Entity entity, FluidType type) {
        return getFluidTypeHeight(entity, type) > 0.0;
    }

    public static boolean isInFluidType(Entity entity) {
        return !HEIGHTS.getOrDefault(entity, Map.of()).isEmpty();
    }
}

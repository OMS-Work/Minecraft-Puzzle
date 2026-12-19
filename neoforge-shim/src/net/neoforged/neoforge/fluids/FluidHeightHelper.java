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

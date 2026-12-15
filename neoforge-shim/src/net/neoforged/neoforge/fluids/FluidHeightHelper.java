/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

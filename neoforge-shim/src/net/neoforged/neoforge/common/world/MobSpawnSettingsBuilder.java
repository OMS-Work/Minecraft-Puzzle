/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.world;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.MobSpawnSettings;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Wraps a vanilla MobSpawnSettings.Builder with NeoForge-style accessors. */
public class MobSpawnSettingsBuilder {

    private final MobSpawnSettings.Builder delegate;

    public MobSpawnSettingsBuilder() {
        this.delegate = new MobSpawnSettings.Builder();
    }

    public MobSpawnSettingsBuilder(MobSpawnSettings.Builder delegate) {
        this.delegate = delegate;
    }

    public MobSpawnSettings.Builder addMobCharge(EntityType<?> type, double energyBudget, double charge) {
        return delegate.addMobCharge(type, energyBudget, charge);
    }

    @SuppressWarnings("unchecked")
    public List<MobSpawnSettings.SpawnerData> getSpawner(MobCategory category) {
        try {
            Field f = MobSpawnSettings.Builder.class.getDeclaredField("spawners");
            f.setAccessible(true);
            Map<MobCategory, List<MobSpawnSettings.SpawnerData>> map =
                    (Map<MobCategory, List<MobSpawnSettings.SpawnerData>>) f.get(delegate);
            return map.computeIfAbsent(category, c -> new ArrayList<>());
        } catch (ReflectiveOperationException e) {
            return new ArrayList<>();
        }
    }
}

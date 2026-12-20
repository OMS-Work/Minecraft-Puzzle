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

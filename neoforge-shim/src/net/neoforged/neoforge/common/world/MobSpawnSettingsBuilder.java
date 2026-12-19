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

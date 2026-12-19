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

import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;

/** Mutable biome info wrapper. */
public class ModifiableBiomeInfo {

    public static class BiomeInfo {
        private final BiomeGenerationSettings generationSettings;
        private final MobSpawnSettings mobSpawnSettings;
        private final BiomeSpecialEffects specialEffects;

        public BiomeInfo(BiomeGenerationSettings generationSettings, MobSpawnSettings mobSpawnSettings,
                         BiomeSpecialEffects specialEffects) {
            this.generationSettings = generationSettings;
            this.mobSpawnSettings = mobSpawnSettings;
            this.specialEffects = specialEffects;
        }

        public BiomeGenerationSettings generationSettings() { return generationSettings; }
        public MobSpawnSettings mobSpawnSettings() { return mobSpawnSettings; }
        public BiomeSpecialEffects getSpecialEffects() { return specialEffects; }

        public static class Builder {
            public BiomeGenerationSettingsBuilder getGenerationSettings() { return new BiomeGenerationSettingsBuilder(); }
            public MobSpawnSettingsBuilder getMobSpawnSettings() { return new MobSpawnSettingsBuilder(); }
            public BiomeSpecialEffects.Builder getSpecialEffects() { return null; }
        }
    }
}

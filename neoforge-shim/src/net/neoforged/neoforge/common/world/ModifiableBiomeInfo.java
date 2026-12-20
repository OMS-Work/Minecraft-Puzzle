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

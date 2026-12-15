/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

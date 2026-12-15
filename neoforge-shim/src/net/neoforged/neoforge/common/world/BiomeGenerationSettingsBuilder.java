/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.world;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Mutable view of biome generation settings. */
public class BiomeGenerationSettingsBuilder {

    public BiomeGenerationSettings.PlainBuilder addFeature(GenerationStep.Decoration step, Holder<PlacedFeature> feature) {
        return null;
    }

    public java.util.List<Holder<PlacedFeature>> getFeatures(GenerationStep.Decoration step) {
        return java.util.List.of();
    }
}

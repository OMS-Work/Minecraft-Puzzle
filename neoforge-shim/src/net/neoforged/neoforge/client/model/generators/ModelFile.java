/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.model.generators;

import net.minecraft.resources.ResourceLocation;

/** Minimal datagen model reference used by NeoForge mods' data providers. */
public class ModelFile {

    private final ResourceLocation location;

    public ModelFile(ResourceLocation location) {
        this.location = location;
    }

    public ModelFile(ResourceLocation parent, ResourceLocation location) {
        this.location = location;
    }

    public ResourceLocation getLocation() {
        return location;
    }

    public static class UncheckedModelFile extends ModelFile {
        public UncheckedModelFile(ResourceLocation location) {
            super(location);
        }
    }

    public static class ExistingModelFile extends ModelFile {
        public ExistingModelFile(ResourceLocation parent, net.neoforged.neoforge.common.data.ExistingFileHelper helper) {
            super(parent, parent);
        }
    }
}

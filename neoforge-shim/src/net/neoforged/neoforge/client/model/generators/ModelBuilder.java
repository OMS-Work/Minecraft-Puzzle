/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.model.generators;

import net.minecraft.resources.ResourceLocation;

/** Minimal model builder surface referenced by datagen providers. */
public class ModelBuilder extends ModelFile {

    public ModelBuilder(ResourceLocation parent, ResourceLocation location) {
        super(parent, location);
    }

    public ModelBuilder parent(ResourceLocation parent) {
        return this;
    }

    public ModelBuilder texture(String key, ResourceLocation texture) {
        return this;
    }

    public ModelBuilder texture(String key, String texture) {
        return this;
    }

    public ModelBuilder element() {
        return this;
    }

    public ModelBuilder text(String key) {
        return this;
    }

    public ModelBuilder loader(ResourceLocation loader) {
        return this;
    }
}

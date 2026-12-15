/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.model.generators;

import net.minecraft.resources.ResourceLocation;

/** Datagen-only block model builder. */
public class BlockModelBuilder extends ModelBuilder {

    public BlockModelBuilder(ResourceLocation parent, ResourceLocation location) {
        super(parent, location);
    }
}

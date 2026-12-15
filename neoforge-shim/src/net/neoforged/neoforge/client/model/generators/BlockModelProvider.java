/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.client.model.generators;

import net.minecraft.data.DataProvider;

/** Datagen-only block model provider. */
public abstract class BlockModelProvider implements DataProvider {

    public BlockModelBuilder getBuilder(String path) {
        return null;
    }

    public BlockModelBuilder cubeAll(net.minecraft.world.level.block.Block block) {
        return null;
    }
}

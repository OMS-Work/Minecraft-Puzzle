/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.data;

import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.level.block.Block;

/** Block tag provider base. */
public abstract class BlockTagsProvider extends TagsProvider<Block> {

    protected BlockTagsProvider(net.minecraft.data.PackOutput output,
                                java.util.concurrent.CompletableFuture<net.minecraft.core.HolderLookup.Provider> lookup,
                                String modId) {
        super(output, net.minecraft.core.registries.Registries.BLOCK, lookup);
    }
}

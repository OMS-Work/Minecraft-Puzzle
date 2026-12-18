/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.registries;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;

/** Block-specific deferred holder, matching NeoForge's type shape. */
public class DeferredBlock<T extends Block> extends DeferredHolder<Block, T>
        implements net.minecraft.world.level.ItemLike {

    public DeferredBlock(ResourceKey<Block> key) {
        super(key);
    }

    @Override
    public net.minecraft.world.item.Item asItem() {
        Block block = get();
        return block == null ? net.minecraft.world.item.Items.AIR : block.asItem();
    }
}

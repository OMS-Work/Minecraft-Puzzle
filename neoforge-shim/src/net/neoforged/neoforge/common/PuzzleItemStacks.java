/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** Null-tolerant ItemLike resolution used by the ItemStack constructor guard. */
public final class PuzzleItemStacks {

    private PuzzleItemStacks() {
    }

    public static Item resolve(ItemLike like) {
        return like == null ? Items.AIR : like.asItem();
    }
}

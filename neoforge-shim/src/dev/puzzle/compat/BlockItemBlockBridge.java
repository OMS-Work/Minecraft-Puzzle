/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.lang.reflect.Field;

/** Best-effort block resolution for BlockItems constructed before their block existed. */
public final class BlockItemBlockBridge {

    private static Field blockField;
    private static Field itemField;

    private BlockItemBlockBridge() {
    }

    /** Resolves Block.asItem() without keeping a stale AIR cache from early registration queries. */
    public static Item asItem(Block block) {
        Item cached = null;
        try {
            if (itemField == null) {
                try {
                    itemField = Block.class.getDeclaredField("item");
                } catch (NoSuchFieldException missing) {
                    for (Field field : Block.class.getDeclaredFields()) {
                        if (field.getType() == Item.class) {
                            itemField = field;
                            break;
                        }
                    }
                }
                if (itemField != null) {
                    itemField.setAccessible(true);
                }
            }
            if (itemField != null) {
                cached = (Item) itemField.get(block);
                if (cached != null && cached != Items.AIR) {
                    return cached;
                }
            }
            Item found = Item.byBlock(block);
            if (found != null && found != Items.AIR) {
                if (itemField != null) {
                    itemField.set(block, found);
                }
                return found;
            }
            return cached != null ? cached : Items.AIR;
        } catch (Throwable ignored) {
            return cached != null ? cached : Items.AIR;
        }
    }

    public static Block block(BlockItem item) {
        try {
            if (blockField == null) {
                for (Field field : BlockItem.class.getDeclaredFields()) {
                    if (field.getType() == Block.class) {
                        field.setAccessible(true);
                        blockField = field;
                        break;
                    }
                }
            }
            Block block = blockField == null ? null : (Block) blockField.get(item);
            if (block != null) {
                return block;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            Block resolved = BuiltInRegistries.BLOCK.get(id);
            if (resolved != null && blockField != null) {
                blockField.set(item, resolved);
            }
            return resolved;
        } catch (Throwable ignored) {
            return null;
        }
    }
}

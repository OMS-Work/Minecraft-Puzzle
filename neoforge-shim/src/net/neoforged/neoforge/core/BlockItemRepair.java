/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.core;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.lang.reflect.Field;
import java.util.Map;

/** Repairs BlockItems whose block was not available when the item was constructed. */
public final class BlockItemRepair {

    private static boolean done;

    private BlockItemRepair() {
    }

    @SuppressWarnings("unchecked")
    public static synchronized void repairAll() {
        if (done) {
            return;
        }
        done = true;
        int fixed = 0;
        int relinked = 0;
        try {
            Field blockField = null;
            for (Field field : BlockItem.class.getDeclaredFields()) {
                if (field.getType() == Block.class) {
                    field.setAccessible(true);
                    blockField = field;
                    break;
                }
            }
            Field byBlockField = null;
            for (Field field : Item.class.getDeclaredFields()) {
                if ("BY_BLOCK".equals(field.getName()) && Map.class.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    byBlockField = field;
                    break;
                }
            }
            if (byBlockField == null) {
                for (Field field : Item.class.getDeclaredFields()) {
                    if (Map.class.isAssignableFrom(field.getType())) {
                        field.setAccessible(true);
                        Object value = field.get(null);
                        if (value instanceof Map<?, ?> map && (map.isEmpty()
                                || map.keySet().iterator().next() instanceof Block)) {
                            byBlockField = field;
                            break;
                        }
                    }
                }
            }
            Map<Block, Item> byBlock = byBlockField == null ? null : (Map<Block, Item>) byBlockField.get(null);
            for (Item item : BuiltInRegistries.ITEM) {
                if (!(item instanceof BlockItem blockItem)) {
                    continue;
                }
                Block block = blockField == null ? null : (Block) blockField.get(blockItem);
                if (block == null) {
                    ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                    block = BuiltInRegistries.BLOCK.get(id);
                    if (block != null && blockField != null) {
                        blockField.set(blockItem, block);
                        fixed++;
                    }
                }
                if (block != null && byBlock != null && byBlock.get(block) != item) {
                    byBlock.put(block, item);
                    relinked++;
                }
                if (block != null) {
                    try {
                        for (Field field : Block.class.getDeclaredFields()) {
                            if (field.getType() == Item.class) {
                                field.setAccessible(true);
                                field.set(block, item);
                                break;
                            }
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
            if (fixed > 0 || relinked > 0) {
                System.out.println("[Puzzle] block items repaired: null-block=" + fixed + " by-block=" + relinked);
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] block item repair failed: " + failure);
        }
    }
}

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
import net.minecraft.world.level.block.Block;

import java.lang.reflect.Field;

/** Best-effort block resolution for BlockItems constructed before their block existed. */
public final class BlockItemBlockBridge {

    private static Field blockField;

    private BlockItemBlockBridge() {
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

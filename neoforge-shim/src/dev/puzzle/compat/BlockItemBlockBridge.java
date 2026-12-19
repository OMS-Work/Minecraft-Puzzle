/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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

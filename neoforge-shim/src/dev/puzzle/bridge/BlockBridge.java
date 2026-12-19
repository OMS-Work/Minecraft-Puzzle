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
package dev.puzzle.bridge;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Game-loader bridges for block/item registration compatibility. */
public final class BlockBridge {

    private static Field blockField;
    private static Field itemField;

    private BlockBridge() {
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
            // Some mixin combinations rebuild BlockItem and drop the BY_BLOCK registration patch. Fall back to scanning the item registry once so ghost renderers still see the item.
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(block);
            for (Item candidate : BuiltInRegistries.ITEM) {
                if (candidate instanceof BlockItem item && block(item) == block) {
                    if (itemField != null) {
                        itemField.set(block, candidate);
                    }
                    return candidate;
                }
            }
            // FramedBlocks 10.5.3 registers ghost behaviour for its itemless legacy framed_vertical_double_half_slope block.
            if (blockId != null && "framedblocks".equals(blockId.getNamespace())) {
                Item placeholder = new BlockItem(block, new Item.Properties());
                if (itemField != null) {
                    itemField.set(block, placeholder);
                }
                System.out.println("[Puzzle] compat: placeholder BlockItem for itemless " + blockId);
                return placeholder;
            }
            return cached != null ? cached : Items.AIR;
        } catch (Throwable ignored) {
            return cached != null ? cached : Items.AIR;
        }
    }

    /** Fabric API's addSupportedBlock must replace the immutable validBlocks set. */
    @SuppressWarnings("unchecked")
    public static void addSupportedBlock(BlockEntityType<?> type, Block block) {
        if (type == null || block == null) {
            return;
        }
        try {
            Field field = BlockEntityType.class.getDeclaredField("validBlocks");
            field.setAccessible(true);
            Object value = field.get(type);
            if (!(value instanceof Set<?> current)) {
                return;
            }
            if (current.contains(block)) {
                return;
            }
            Set<Block> mutable = new HashSet<>((Set<Block>) current);
            mutable.add(block);
            field.set(type, mutable);
        } catch (Throwable ignored) {
            // keep original immutable set if reflection is blocked
        }
    }
}

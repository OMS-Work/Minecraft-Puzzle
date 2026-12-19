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
package net.neoforged.neoforge.event;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiPredicate;

/** Fired to let mods register additional valid blocks for a block entity type. */
public class BlockEntityTypeAddBlocksEvent extends Event implements IModBusEvent {

    public BlockEntityTypeAddBlocksEvent() {
    }

    public void modify(BlockEntityType<?> type, Block... blocks) {
        addValidBlocks(type, blocks);
    }

    public void modify(ResourceKey<BlockEntityType<?>> type, Block... blocks) {
        if (type == null) {
            return;
        }
        addValidBlocks(BuiltInRegistries.BLOCK_ENTITY_TYPE.get(type.location()), blocks);
    }

    public void modify(BiPredicate<ResourceKey<BlockEntityType<?>>, BlockEntityType<?>> predicate, Block... blocks) {
        if (predicate == null) {
            return;
        }
        for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            if (type != null && predicate.test(
                    BuiltInRegistries.BLOCK_ENTITY_TYPE.getResourceKey(type).orElse(null), type)) {
                addValidBlocks(type, blocks);
            }
        }
    }

    private static void addValidBlocks(BlockEntityType<?> type, Block... blocks) {
        if (type == null || blocks == null) {
            return;
        }
        try {
            Field field = BlockEntityType.class.getDeclaredField("validBlocks");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            Set<Block> set = (Set<Block>) field.get(type);
            if (set == null) {
                return;
            }
            Set<Block> copy = new HashSet<>(set);
            copy.addAll(Arrays.asList(blocks));
            field.set(type, copy);
        } catch (Throwable ignored) {
            // validBlocks is widened to public/non-final by NeoForgeFinalFieldCompat; if the reflection still fails we keep the previous set rather than crashing a mod event.
        }
    }
}

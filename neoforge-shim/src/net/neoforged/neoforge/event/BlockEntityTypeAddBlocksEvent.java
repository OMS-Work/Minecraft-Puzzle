/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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

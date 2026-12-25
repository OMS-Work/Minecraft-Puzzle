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
package net.minecraftforge.impl;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Implements Forge's {@code IForgeBlockEntity.getRenderBoundingBox()} for the method grafted onto
 * {@code BlockEntity} by {@code BlockEntityExtensionCompat}.
 */
public final class ForgeBlockEntityBridge {

    public static final AABB INFINITE_EXTENT_AABB = new AABB(
            Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY,
            Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);

    private ForgeBlockEntityBridge() {
    }

    public static AABB getRenderBoundingBox(BlockEntity blockEntity) {
        AABB result = INFINITE_EXTENT_AABB;
        BlockState state = blockEntity.getBlockState();
        Block block = state.getBlock();
        BlockPos pos = blockEntity.getBlockPos();
        if (block == Blocks.ENCHANTING_TABLE) {
            result = new AABB(pos);
        } else if (block == Blocks.CHEST || block == Blocks.TRAPPED_CHEST) {
            result = AABB.encapsulatingFullBlocks(pos.offset(-1, 0, -1), pos.offset(1, 0, 1));
        } else if (block == Blocks.STRUCTURE_BLOCK) {
            result = INFINITE_EXTENT_AABB;
        } else if (block != null && block != Blocks.BEACON) {
            AABB collisionBox = null;
            try {
                Level level = blockEntity.getLevel();
                VoxelShape shape = state.getCollisionShape(level, pos);
                if (!shape.isEmpty()) {
                    collisionBox = shape.bounds().move(pos);
                }
            } catch (Exception ignored) {
                collisionBox = AABB.encapsulatingFullBlocks(
                        pos.offset(-1, 0, -1), pos.offset(1, 1, 1));
            }
            if (collisionBox != null) {
                result = collisionBox;
            }
        }
        return result;
    }
}

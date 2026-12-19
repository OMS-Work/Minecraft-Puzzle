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
package net.neoforged.neoforge.common.util;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Snapshot of a block (state + block entity data) that mods can restore later. NeoForge exposes this through {@code BlockSnapshot.create(dimension, level, pos)}. */
public class BlockSnapshot {

    private final ResourceKey<Level> dimension;
    private final BlockPos pos;
    private final BlockState state;
    private final CompoundTag tag;
    private final int flags;
    private final LevelAccessor level;

    private BlockSnapshot(ResourceKey<Level> dimension, BlockPos pos, BlockState state, CompoundTag tag,
                          int flags, LevelAccessor level) {
        this.dimension = dimension;
        this.pos = pos;
        this.state = state;
        this.tag = tag;
        this.flags = flags;
        this.level = level;
    }

    public static BlockSnapshot create(ResourceKey<Level> dimension, LevelAccessor level, BlockPos pos) {
        return create(dimension, level, pos, 3);
    }

    public static BlockSnapshot create(ResourceKey<Level> dimension, LevelAccessor level, BlockPos pos, int flags) {
        BlockState state = level.getBlockState(pos);
        CompoundTag tag = null;
        try {
            if (level instanceof Level world) {
                BlockEntity blockEntity = world.getBlockEntity(pos);
                if (blockEntity != null) {
                    tag = blockEntity.saveWithFullMetadata(world.registryAccess());
                }
            }
        } catch (Throwable ignored) {
            // Snapshotting block entity data is best-effort; the block state alone is still valid.
        }
        return new BlockSnapshot(dimension, pos.immutable(), state, tag, flags, level);
    }

    public ResourceKey<Level> getDimension() {
        return dimension;
    }

    public BlockPos getPos() {
        return pos;
    }

    public BlockState getState() {
        return state;
    }

    public int getFlags() {
        return flags;
    }

    /** Current block state at the snapshot position. */
    public BlockState getCurrentState() {
        try {
            return level.getBlockState(pos);
        } catch (Throwable ignored) {
            return state;
        }
    }

    public boolean restore() {
        return restore(3);
    }

    public boolean restore(int restoreFlags) {
        try {
            if (level instanceof Level world) {
                boolean restored = world.setBlock(pos, state, restoreFlags);
                if (restored && tag != null) {
                    BlockEntity blockEntity = world.getBlockEntity(pos);
                    if (blockEntity != null) {
                        blockEntity.loadWithComponents(tag, world.registryAccess());
                        blockEntity.setChanged();
                    }
                }
                return restored;
            }
        } catch (Throwable ignored) {
            // Fall through: report failure to the caller instead of crashing.
        }
        return false;
    }
}

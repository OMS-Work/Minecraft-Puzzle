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
package net.minecraftforge.common.util;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shape stub of Forge's {@code BlockSnapshot}.
 *
 * <p>Only the state/pos/level accessors used by the Forge block placement events are backed here.
 * Block-entity NBT capture, {@code restore()} and weak-reference level retention are not bridged in
 * this lane; the real Forge snapshot is a captured, immutable world record.</p>
 */
public class BlockSnapshot {

    private final ResourceKey<Level> dim;
    private final LevelAccessor level;
    private final BlockPos pos;
    private final BlockState replaced;

    protected BlockSnapshot(ResourceKey<Level> dim, LevelAccessor level, BlockPos pos,
                            BlockState replaced) {
        this.dim = dim;
        this.level = level;
        this.pos = pos.immutable();
        this.replaced = replaced;
    }

    public static BlockSnapshot create(ResourceKey<Level> dim, LevelAccessor level, BlockPos pos) {
        return new BlockSnapshot(dim, level, pos, level.getBlockState(pos));
    }

    public LevelAccessor getLevel() {
        return level;
    }

    public BlockPos getPos() {
        return pos;
    }

    /** The block state that was replaced at the snapshot position. */
    public BlockState getReplacedBlock() {
        return replaced;
    }

    /** The current block state at the snapshot position (re-read from the live level when possible). */
    public BlockState getCurrentBlock() {
        return level == null ? replaced : level.getBlockState(pos);
    }
}

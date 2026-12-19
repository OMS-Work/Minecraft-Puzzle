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
package net.neoforged.neoforge.common.extensions;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.BlockCapability;

/** NeoForge adds these hooks to {@link BlockEntity} itself (via mixin + AT). */
public interface IBlockEntityExtension {

    /** Called when the block entity is added to a level (on place / on chunk load). */
    default void onLoad() {
    }

    /** Called when the block entity is unloaded with its chunk. */
    default void onChunkUnload() {
    }

    /** NeoForge helper; returns this block entity typed as itself. */
    @SuppressWarnings("unchecked")
    default BlockEntity getSelf() {
        return (BlockEntity) (Object) this;
    }

    /** Called when the block entity is removed so capability caches can be cleared. */
    default void invalidateCaps() {
    }

    /** Resolved lazily by mods; delegates to the block capability providers registered for this pos. */
    @SuppressWarnings("unchecked")
    default <T, C> T getCapability(BlockCapability<T, C> capability, C context) {
        Level level = getSelf().getLevel();
        if (level == null) {
            return null;
        }
        return capability.getCapability(level, getSelf().getBlockPos(),
                level.getBlockState(getSelf().getBlockPos()), getSelf(), context);
    }

    /** Convenience overload without a context. */
    default <T> T getCapability(BlockCapability<T, Void> capability) {
        return getCapability(capability, null);
    }
}

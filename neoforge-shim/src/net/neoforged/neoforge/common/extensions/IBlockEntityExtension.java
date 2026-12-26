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
package net.neoforged.neoforge.common.extensions;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.client.model.data.ModelData;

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

    /** Requests a refresh of the cached model data for this block entity on the client. */
    default void requestModelDataUpdate() {
        net.neoforged.neoforge.client.model.data.ModelDataManager.requestRefreshFor(getSelf());
    }

    /** Returns the model data used while baking the block entity's model on the client. */
    default ModelData getModelData() {
        return ModelData.EMPTY;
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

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

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.BlockCapability;

import javax.annotation.Nullable;

/** NeoForge counterpart: level-side block capability queries. Grafted onto vanilla Level by {@code CapabilityExtensionCompat}. */
public interface ILevelExtension {

    default Level getSelf() {
        return (Level) (Object) this;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    default <T, C> T getCapability(BlockCapability<T, C> capability, BlockPos pos, @Nullable C context) {
        return capability.getCapability(getSelf(), pos, getSelf().getBlockState(pos),
                getSelf().getBlockEntity(pos), context);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    default <T, C> T getCapability(BlockCapability<T, C> capability, BlockPos pos) {
        return getCapability(capability, pos, null);
    }
}

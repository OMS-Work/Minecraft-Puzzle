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
package net.minecraftforge.common.extensions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Forge extension surface on {@code BlockGetter} / {@code LevelReader} static types (Forge 1.21.1
 * {@code IForgeBlockGetter}).
 *
 * <p>Real Forge mixes this into the vanilla reader types so a statically typed
 * {@code BlockGetter} can resolve a capability directly. The shim exposes the same method shape;
 * resolution delegates to the {@code CapabilityAttachBridge} world-level path (block entity →
 * chunk → level provider). The vanilla reader classes are not patched to implement this interface
 * on the headless path; that mixin application remains a residual of the real-server lane.
 */
public interface IForgeBlockGetter {

    /**
     * Resolve a capability from this reader at the given position (block entity, chunk or level
     * provider). The side may be {@code null} for unsided lookups.
     */
    default <T> LazyOptional<T> getCapability(Capability<T> capability, BlockPos pos, Direction side) {
        return net.minecraftforge.impl.CapabilityAttachBridge.resolveAt(
                this, pos, capability, side);
    }

    /** Unsided variant of {@link #getCapability(Capability, BlockPos, Direction)}. */
    default <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        return net.minecraftforge.impl.CapabilityAttachBridge.resolve(
                this, capability, side);
    }
}

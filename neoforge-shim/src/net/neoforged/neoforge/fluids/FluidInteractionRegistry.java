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
package net.neoforged.neoforge.fluids;

import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Registry of fluid-to-fluid and fluid-to-block interactions. */
public final class FluidInteractionRegistry {

    /** Referenced by Create's {@code FluidInteractionRegistryAccessor}. */
    private static final java.util.Map<FluidType, java.util.Map<Object, InteractionInformation>> INTERACTIONS =
            new java.util.IdentityHashMap<>();

    private FluidInteractionRegistry() {
    }

    public static void addInteraction(FluidType fluidType, InteractionInformation information) {
    }

    /** Marker implemented by fluid types that take part in interactions. */
    public interface HasFluidInteraction {
        FluidType getFluidType();
    }

    public static class InteractionInformation {

        public record Interaction(BlockPos pos, Level level) {
        }

        public InteractionInformation(Predicate<Interaction> predicate) {
        }

        public InteractionInformation(FluidType type, java.util.function.Function<Interaction, ?> resolver) {
        }

        public InteractionInformation(HasFluidInteraction target,
                net.minecraft.world.level.block.state.BlockState state) {
        }

        public InteractionInformation(FluidType type, net.minecraft.world.level.block.state.BlockState state) {
        }
    }
}

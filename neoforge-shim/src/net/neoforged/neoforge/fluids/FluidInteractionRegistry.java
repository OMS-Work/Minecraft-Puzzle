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

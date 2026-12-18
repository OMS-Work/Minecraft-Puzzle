/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

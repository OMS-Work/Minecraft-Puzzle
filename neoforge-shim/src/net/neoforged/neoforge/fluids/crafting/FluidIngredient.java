/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.fluids.crafting;

import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.fluids.FluidStack;

/** Fluid ingredient base. */
public abstract class FluidIngredient {

    public static final FluidIngredient EMPTY = new FluidIngredient() {
        @Override
        public FluidIngredientType getType() {
            return null;
        }

        @Override
        public boolean test(FluidStack stack) {
            return true;
        }
    };

    public static final MapCodec<FluidIngredient> MAP_CODEC_NONEMPTY = MapCodec.unit(EMPTY);

    public static final com.mojang.serialization.Codec<FluidIngredient> CODEC =
            MAP_CODEC_NONEMPTY.codec();

    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,
            FluidIngredient> STREAM_CODEC = net.minecraft.network.codec.StreamCodec.unit(EMPTY);

    public abstract FluidIngredientType getType();

    public boolean test(FluidStack stack) {
        return true;
    }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.fluids;

/** Simple fluid content wrapper. */
public final class SimpleFluidContent {

    public static final com.mojang.serialization.Codec<SimpleFluidContent> CODEC =
            com.mojang.serialization.Codec.INT.xmap(
                    ignored -> new SimpleFluidContent(FluidStack.EMPTY), content -> 0);

    public static final net.minecraft.network.codec.StreamCodec<
            net.minecraft.network.RegistryFriendlyByteBuf, SimpleFluidContent> STREAM_CODEC =
            net.minecraft.network.codec.StreamCodec.unit(new SimpleFluidContent(FluidStack.EMPTY));

    private final FluidStack stack;

    private SimpleFluidContent(FluidStack stack) {
        this.stack = stack;
    }

    public static SimpleFluidContent copyOf(FluidStack stack) {
        return new SimpleFluidContent(stack);
    }

    public FluidStack copy() {
        return stack;
    }
}

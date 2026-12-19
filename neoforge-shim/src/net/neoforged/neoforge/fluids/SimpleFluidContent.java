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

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

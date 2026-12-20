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
package net.minecraftforge.fluids;

import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * A mutable fluid tank view (Forge 1.21.1 {@code IFluidTank}). Implemented by tank templates and
 * exposed to mods that read a container's contents directly.
 */
public interface IFluidTank {

    /** The fluid currently held; {@link FluidStack#EMPTY} when empty. */
    FluidStack getFluid();

    /** Amount of fluid currently held. */
    int getFluidAmount();

    /** Maximum capacity of this tank. */
    int getCapacity();

    /** Whether {@code stack} is accepted by this tank's validator. */
    boolean isFluidValid(FluidStack stack);

    /** Fill the tank; returns the accepted amount. */
    int fill(FluidStack resource, IFluidHandler.FluidAction action);

    /** Drain up to {@code maxDrain}. */
    FluidStack drain(int maxDrain, IFluidHandler.FluidAction action);

    /** Drain a fluid matching {@code resource}. */
    FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action);
}

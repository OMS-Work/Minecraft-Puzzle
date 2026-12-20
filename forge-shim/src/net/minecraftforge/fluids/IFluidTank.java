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

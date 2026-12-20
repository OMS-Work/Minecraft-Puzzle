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
package net.minecraftforge.fluids.capability;

import net.minecraftforge.fluids.FluidStack;

/**
 * Fluid handler capability surface (Forge 1.21.1 {@code IFluidHandler}).
 *
 * <p>Actions are dispatched through {@link FluidAction}: {@code SIMULATE} computes the result
 * without mutating the tank; {@code EXECUTE} applies the change for real. {@code fill} returns
 * the amount accepted; {@code drain} returns the drained fluid stack (empty when nothing fits).</p>
 */
public interface IFluidHandler {

    /** Whether an operation is a simulation or a real execution. */
    enum FluidAction {
        SIMULATE,
        EXECUTE;

        public boolean simulate() {
            return this == SIMULATE;
        }

        public boolean execute() {
            return this == EXECUTE;
        }
    }

    /** Number of tanks backed by this handler. */
    int getTanks();

    /** The fluid currently in {@code tank} (never null; {@link FluidStack#EMPTY} when empty). */
    FluidStack getFluidInTank(int tank);

    /** Maximum amount {@code tank} can hold. */
    int getTankCapacity(int tank);

    /** Whether {@code stack} may be accepted by {@code tank}. */
    boolean isFluidValid(int tank, FluidStack stack);

    /**
     * Fill {@code tank} with {@code resource}.
     *
     * @return the amount actually (or hypothetically, when simulating) accepted
     */
    int fill(FluidStack resource, FluidAction action);

    /** Drain a fluid matching {@code resource} from the handler. */
    FluidStack drain(FluidStack resource, FluidAction action);

    /** Drain up to {@code maxDrain} from the handler. */
    FluidStack drain(int maxDrain, FluidAction action);
}

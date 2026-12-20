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

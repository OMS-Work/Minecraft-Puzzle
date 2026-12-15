/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.fluids.capability;

import net.neoforged.neoforge.fluids.FluidStack;

/** Fluid handler capability surface. */
public interface IFluidHandler {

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

    int getTanks();

    FluidStack getFluidInTank(int tank);

    int getTankCapacity(int tank);

    boolean isFluidValid(int tank, FluidStack stack);

    int fill(FluidStack resource, FluidAction action);

    FluidStack drain(FluidStack resource, FluidAction action);

    FluidStack drain(int maxDrain, FluidAction action);
}

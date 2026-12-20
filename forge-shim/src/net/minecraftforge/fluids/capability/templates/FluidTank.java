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
package net.minecraftforge.fluids.capability.templates;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.function.Predicate;

/**
 * A single-tank fluid handler (Forge 1.21.1 {@code capability.templates.FluidTank}).
 *
 * <p>Fill/drain follow the real Forge contract: {@link IFluidHandler.FluidAction#SIMULATE} only
 * reports the hypothetical movement without touching the stored fluid; {@code EXECUTE} applies
 * it. A validator rejects disallowed fluids; a tank holding one fluid refuses a different one.
 * NBT round-trip persists the fluid and the capacity.</p>
 */
public class FluidTank implements IFluidHandler, IFluidTank {

    protected Predicate<FluidStack> validator = stack -> true;
    protected FluidStack fluid = FluidStack.EMPTY;
    protected int capacity;

    public FluidTank(int capacity) {
        this.capacity = capacity;
    }

    public FluidTank(int capacity, Predicate<FluidStack> validator) {
        this.capacity = capacity;
        this.validator = validator == null ? stack -> true : validator;
    }

    public FluidTank setCapacity(int capacity) {
        this.capacity = capacity;
        return this;
    }

    public FluidTank setValidator(Predicate<FluidStack> validator) {
        this.validator = validator == null ? stack -> true : validator;
        return this;
    }

    @Override
    public boolean isFluidValid(FluidStack stack) {
        return stack != null && !stack.isEmpty() && validator.test(stack);
    }

    @Override
    public int getCapacity() {
        return capacity;
    }

    @Override
    public FluidStack getFluid() {
        return fluid;
    }

    @Override
    public int getFluidAmount() {
        return fluid.getAmount();
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return getFluid();
    }

    @Override
    public int getTankCapacity(int tank) {
        return getCapacity();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return isFluidValid(stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty() || !isFluidValid(resource)) {
            return 0;
        }
        if (!fluid.isEmpty() && !fluid.isFluidEqual(resource)) {
            return 0;
        }
        int filled = Math.min(capacity - fluid.getAmount(), resource.getAmount());
        if (filled <= 0) {
            return 0;
        }
        if (action.execute()) {
            if (fluid.isEmpty()) {
                fluid = new FluidStack(resource, filled);
            } else {
                fluid.grow(filled);
            }
            onContentsChanged();
        }
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource == null || resource.isEmpty() || !resource.isFluidEqual(fluid)) {
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (fluid.isEmpty() || maxDrain <= 0) {
            return FluidStack.EMPTY;
        }
        int drained = Math.min(maxDrain, fluid.getAmount());
        FluidStack result = new FluidStack(fluid, drained);
        if (action.execute()) {
            fluid.shrink(drained);
            if (fluid.getAmount() <= 0) {
                fluid = FluidStack.EMPTY;
            }
            onContentsChanged();
        }
        return result;
    }

    /** Restore fluid (and optional capacity) from {@code tag}. */
    public FluidTank readFromNBT(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return this;
        }
        fluid = FluidStack.loadFluidStackFromNBT(tag);
        if (tag.contains("Capacity")) {
            capacity = tag.getInt("Capacity");
        }
        return this;
    }

    /** Write the fluid and capacity into a new tag. */
    public CompoundTag writeToNBT(CompoundTag tag) {
        fluid.writeToNBT(tag);
        tag.putInt("Capacity", capacity);
        return tag;
    }

    /** Hook for subclasses reacting to content changes; default no-op. */
    protected void onContentsChanged() {
    }

    public void setFluid(FluidStack fluid) {
        this.fluid = fluid == null ? FluidStack.EMPTY : fluid;
        onContentsChanged();
    }

    public boolean isEmpty() {
        return fluid.isEmpty();
    }

    /** Remaining free space in the tank. */
    public int getSpace() {
        return Math.max(0, capacity - fluid.getAmount());
    }
}

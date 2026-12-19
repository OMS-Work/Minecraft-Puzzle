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
package net.neoforged.neoforge.items.wrapper;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Concatenation of several handlers. */
public class CombinedInvWrapper implements IItemHandler {

    private final IItemHandler[] handlers;

    public CombinedInvWrapper(IItemHandler... handlers) {
        this.handlers = handlers;
    }

    @Override
    public int getSlots() {
        int slots = 0;
        for (IItemHandler handler : handlers) {
            slots += handler.getSlots();
        }
        return slots;
    }

    private IItemHandler handler(int slot) {
        for (IItemHandler handler : handlers) {
            if (slot < handler.getSlots()) {
                return handler;
            }
            slot -= handler.getSlots();
        }
        throw new IndexOutOfBoundsException("slot " + slot);
    }

    private int local(int slot) {
        for (IItemHandler handler : handlers) {
            if (slot < handler.getSlots()) {
                return slot;
            }
            slot -= handler.getSlots();
        }
        return slot;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return handler(slot).getStackInSlot(local(slot));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return handler(slot).insertItem(local(slot), stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return handler(slot).extractItem(local(slot), amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return handler(slot).getSlotLimit(local(slot));
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return handler(slot).isItemValid(local(slot), stack);
    }
}

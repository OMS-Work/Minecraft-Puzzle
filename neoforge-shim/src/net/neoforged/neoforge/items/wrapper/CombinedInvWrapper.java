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

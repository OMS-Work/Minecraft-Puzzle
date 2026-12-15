/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

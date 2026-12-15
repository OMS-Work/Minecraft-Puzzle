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

/** Handler view limited to a slot range. */
public class RangedWrapper implements IItemHandler {

    private final IItemHandler handler;
    private final int min;
    private final int max;

    public RangedWrapper(IItemHandler handler, int min, int max) {
        this.handler = handler;
        this.min = min;
        this.max = max;
    }

    @Override
    public int getSlots() {
        return max - min;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return handler.getStackInSlot(min + slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        return handler.insertItem(min + slot, stack, simulate);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        return handler.extractItem(min + slot, amount, simulate);
    }

    @Override
    public int getSlotLimit(int slot) {
        return handler.getSlotLimit(min + slot);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return handler.isItemValid(min + slot, stack);
    }
}

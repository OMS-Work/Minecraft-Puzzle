/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.items;

import net.minecraft.world.item.ItemStack;

/** Helpers for item handlers. */
public final class ItemHandlerHelper {

    private ItemHandlerHelper() {
    }

    public static ItemStack insertItem(IItemHandler handler, ItemStack stack, boolean simulate) {
        for (int i = 0; i < handler.getSlots() && !stack.isEmpty(); i++) {
            stack = handler.insertItem(i, stack, simulate);
        }
        return stack;
    }

    public static ItemStack insertItemStacked(IItemHandler handler, ItemStack stack, boolean simulate) {
        return insertItem(handler, stack, simulate);
    }

    public static ItemStack extractItem(IItemHandler handler, int slot, int amount, boolean simulate) {
        return handler.extractItem(slot, amount, simulate);
    }

    public static boolean areItemStacksEqual(ItemStack a, ItemStack b) {
        return ItemStack.matches(a, b);
    }
}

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

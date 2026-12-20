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

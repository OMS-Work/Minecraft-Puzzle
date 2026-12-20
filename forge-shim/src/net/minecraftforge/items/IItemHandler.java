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
package net.minecraftforge.items;

import net.minecraft.world.item.ItemStack;

/**
 * Item handler capability surface (Forge 1.21.1 {@code IItemHandler}).
 *
 * <p>Insert/extract take a {@code simulate} flag: when true the call reports what would happen
 * without mutating the handler. {@link #insertItem} returns the remainder (empty when everything
 * was accepted); {@link #extractItem} returns the extracted stack (empty when nothing was taken).
 */
public interface IItemHandler {

    /** Number of slots in this handler. */
    int getSlots();

    /** The stack in {@code slot}; never null ({@link ItemStack#EMPTY} when empty). */
    ItemStack getStackInSlot(int slot);

    /**
     * Insert {@code stack} into {@code slot}.
     *
     * @return the leftover stack (empty when fully accepted)
     */
    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    /**
     * Extract up to {@code amount} from {@code slot}.
     *
     * @return the extracted stack (empty when nothing was taken)
     */
    ItemStack extractItem(int slot, int amount, boolean simulate);

    /** Maximum stack size allowed in {@code slot}. */
    int getSlotLimit(int slot);

    /** Whether {@code stack} is valid for {@code slot}. */
    boolean isItemValid(int slot, ItemStack stack);
}

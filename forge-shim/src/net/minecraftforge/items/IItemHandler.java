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

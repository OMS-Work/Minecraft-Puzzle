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

import net.minecraft.world.entity.player.Player;

/** View over a player's main inventory. */
public class PlayerMainInvWrapper extends RangedWrapper {

    public PlayerMainInvWrapper(Player player) {
        super(new net.neoforged.neoforge.items.IItemHandler() {
            @Override
            public int getSlots() {
                return player.getInventory().getContainerSize();
            }

            @Override
            public net.minecraft.world.item.ItemStack getStackInSlot(int slot) {
                return player.getInventory().getItem(slot);
            }

            @Override
            public net.minecraft.world.item.ItemStack insertItem(int slot, net.minecraft.world.item.ItemStack stack,
                                                                 boolean simulate) {
                return stack;
            }

            @Override
            public net.minecraft.world.item.ItemStack extractItem(int slot, int amount, boolean simulate) {
                return net.minecraft.world.item.ItemStack.EMPTY;
            }

            @Override
            public int getSlotLimit(int slot) {
                return 64;
            }

            @Override
            public boolean isItemValid(int slot, net.minecraft.world.item.ItemStack stack) {
                return true;
            }
        }, 0, player.getInventory().getContainerSize());
    }
}

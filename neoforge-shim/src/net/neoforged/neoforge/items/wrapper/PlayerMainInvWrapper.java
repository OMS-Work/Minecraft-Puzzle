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

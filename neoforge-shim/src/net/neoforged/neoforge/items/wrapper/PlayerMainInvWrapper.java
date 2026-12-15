/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

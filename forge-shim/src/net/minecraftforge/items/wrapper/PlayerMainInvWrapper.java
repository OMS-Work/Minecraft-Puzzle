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
package net.minecraftforge.items.wrapper;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Forge 1.21.1 PlayerMainInvWrapper: InvWrapper restricted to the player's main inventory. */
public class PlayerMainInvWrapper extends InvWrapper {

    private final Inventory inventoryPlayer;
    private Player player;
    private final int mainSize;

    public PlayerMainInvWrapper(Player player) {
        this(player.getInventory());
        this.player = player;
    }

    /** Inventory-backed constructor (the Player overload delegates here). */
    PlayerMainInvWrapper(Inventory inventory) {
        super(inventory);
        this.inventoryPlayer = inventory;
        this.player = inventory.player;
        this.mainSize = inventory.items.size();
    }

    @Override
    public int getSlots() {
        return mainSize;
    }

    @Override
    public int getSlotLimit(int slot) {
        return Math.min(64, getInv().getMaxStackSize());
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        ItemStack remainder = super.insertItem(slot, stack, simulate);
        if (!simulate && remainder.getCount() != stack.getCount()) {
            ItemStack inSlot = getStackInSlot(slot);
            if (!inSlot.isEmpty() && player != null) {
                Level level = player.level();
                if (level != null && level.isClientSide()) {
                    inSlot.setPopTime(5);
                } else if (player instanceof ServerPlayer serverPlayer && serverPlayer.containerMenu != null) {
                    serverPlayer.containerMenu.broadcastChanges();
                }
            }
        }
        return remainder;
    }
}

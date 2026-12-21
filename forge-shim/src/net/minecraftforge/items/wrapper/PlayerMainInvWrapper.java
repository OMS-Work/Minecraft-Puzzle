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

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;

/** Forge 1.21.1 PlayerMainInvWrapper: InvWrapper restricted to the player's main inventory. */
public class PlayerMainInvWrapper extends InvWrapper {

    private final int mainSize;

    public PlayerMainInvWrapper(Player player) {
        this(player.getInventory());
    }

    /** Inventory-backed constructor (the Player overload delegates here). */
    PlayerMainInvWrapper(Inventory inventory) {
        super(inventory);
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
}

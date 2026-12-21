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

/**
 * Forge 1.21.1 {@code net.minecraftforge.items.wrapper.PlayerMainInvWrapper}: {@link InvWrapper}
 * restricted to a player's main inventory ({@code Inventory.items}, 36 slots — hotbar 0-8 followed
 * by the main backpack slots; the armor and off-hand compartments are excluded).
 *
 * <p>Used as the fallback {@code ForgeCapabilities.ITEM_HANDLER} view of a player when no
 * capability provider has been attached to the player object (see
 * {@link net.minecraftforge.items.ItemHandlerHelper#giveItemToPlayer}).</p>
 *
 * <p><b>诚实限制</b>：Forge 在插入/抽取后会通过玩家容器菜单广播变更并触发
 * {@code PlayerContainerEvent}；本 lane 只调用 {@link Inventory#setChanged()} 标记变更，不广播菜单、
 * 不发容器事件。</p>
 */
public class PlayerMainInvWrapper extends InvWrapper {

    private final int mainSize;

    public PlayerMainInvWrapper(Player player) {
        this(player.getInventory());
    }

    /**
     * Inventory-backed constructor (the {@link Player} overload delegates here). Kept package-visible
     * so the wrapper can be exercised without a live player instance.
     */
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

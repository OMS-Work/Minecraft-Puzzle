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

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Helpers for working with {@link IItemHandler} instances (Forge 1.21.1 {@code ItemHandlerHelper}).
 */
public final class ItemHandlerHelper {

    private ItemHandlerHelper() {
    }

    /** Insert {@code stack} across every slot in order; returns the leftover. */
    public static ItemStack insertItem(IItemHandler handler, ItemStack stack, boolean simulate) {
        if (handler == null || stack.isEmpty()) {
            return stack;
        }
        for (int slot = 0; slot < handler.getSlots() && !stack.isEmpty(); slot++) {
            stack = handler.insertItem(slot, stack, simulate);
        }
        return stack;
    }

    /** Whether the two stacks can stack together (same item, components and max stack size). */
    public static boolean canItemStacksStack(ItemStack a, ItemStack b) {
        if (a.isEmpty() || b.isEmpty()) {
            return false;
        }
        return ItemStack.isSameItemSameComponents(a, b) && a.getMaxStackSize() == b.getMaxStackSize();
    }

    /** Copy {@code stack} with a forced count. */
    public static ItemStack copyStackWithSize(ItemStack stack, int size) {
        return stack.copyWithCount(size);
    }

    /**
     * Insert {@code stack}, preferring slots that already hold a compatible stack before empty
     * slots. Returns the leftover.
     */
    public static ItemStack insertItemStacked(IItemHandler handler, ItemStack stack, boolean simulate) {
        if (handler == null || stack.isEmpty()) {
            return stack;
        }
        // Pass 1: top up existing compatible stacks.
        for (int slot = 0; slot < handler.getSlots() && !stack.isEmpty(); slot++) {
            ItemStack existing = handler.getStackInSlot(slot);
            if (!existing.isEmpty() && canItemStacksStack(existing, stack)) {
                stack = handler.insertItem(slot, stack, simulate);
            }
        }
        // Pass 2: fill remaining empty slots.
        for (int slot = 0; slot < handler.getSlots() && !stack.isEmpty(); slot++) {
            if (handler.getStackInSlot(slot).isEmpty()) {
                stack = handler.insertItem(slot, stack, simulate);
            }
        }
        return stack;
    }

    /**
     * Give {@code stack} to the player.
     *
     * <p><b>诚实限制</b>：本 lane 未接玩家背包交互，该方法为 no-op，返回未改变的栈；真实 Forge
     * 会落入玩家背包剩余槽位并丢弃溢出物。</p>
     */
    public static void giveItemToPlayer(Player player, ItemStack stack) {
        // No-op: player inventory interaction lane is not modeled.
    }

    /** Overload carrying a leftover slot hint; no-op in this lane. */
    public static void giveItemToPlayer(Player player, ItemStack stack, int leftoverSlot) {
        giveItemToPlayer(player, stack);
    }

    /**
     * Redstone-level strength of the inventory: 0 when empty, up to 15 scaled by the occupied
     * stack fraction (real Forge formula).
     */
    public static int calcRedstoneFromInventory(IItemHandler handler) {
        if (handler == null) {
            return 0;
        }
        int slots = handler.getSlots();
        if (slots == 0) {
            return 0;
        }
        float filled = 0;
        int stacks = 0;
        for (int slot = 0; slot < slots; slot++) {
            ItemStack stack = handler.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                filled += (float) stack.getCount() / stack.getMaxStackSize();
                stacks++;
            }
        }
        if (stacks == 0) {
            return 0;
        }
        return Math.round(filled / slots * 14) + 1;
    }
}

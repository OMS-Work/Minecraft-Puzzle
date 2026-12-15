/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.items;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Slot that copies items into an item handler. */
public class ItemHandlerCopySlot extends Slot {

    private final IItemHandler handler;

    public ItemHandlerCopySlot(IItemHandler handler, int index, int x, int y) {
        super(handler instanceof net.minecraft.world.Container container ? container : null, index, x, y);
        this.handler = handler;
    }

    @Override
    public ItemStack getItem() {
        return handler.getStackInSlot(getContainerSlot());
    }

    @Override
    public ItemStack remove(int amount) {
        return handler.extractItem(getContainerSlot(), amount, false);
    }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event;

import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/** Fired when one item stack is used on another inside a slot. */
public class ItemStackedOnOtherEvent extends Event implements ICancellableEvent {

    private final ItemStack carriedItem;
    private final ItemStack stackedOnItem;
    private final Slot slot;
    private final ClickAction action;
    private final Player player;
    private final SlotAccess carriedSlotAccess;

    public ItemStackedOnOtherEvent(ItemStack carriedItem, ItemStack stackedOnItem, Slot slot,
                                   ClickAction action, Player player, SlotAccess carriedSlotAccess) {
        this.carriedItem = carriedItem;
        this.stackedOnItem = stackedOnItem;
        this.slot = slot;
        this.action = action;
        this.player = player;
        this.carriedSlotAccess = carriedSlotAccess;
    }

    public ItemStack getCarriedItem() {
        return carriedItem;
    }

    public ItemStack getStackedOnItem() {
        return stackedOnItem;
    }

    public Slot getSlot() {
        return slot;
    }

    public ClickAction getClickAction() {
        return action;
    }

    public Player getPlayer() {
        return player;
    }

    public SlotAccess getCarriedSlotAccess() {
        return carriedSlotAccess;
    }
}

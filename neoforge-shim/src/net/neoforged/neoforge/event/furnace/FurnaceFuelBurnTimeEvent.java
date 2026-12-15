/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.furnace;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

/** Fired to determine the burn time of a furnace fuel. */
public class FurnaceFuelBurnTimeEvent extends Event {

    private final ItemStack itemStack;
    private int burnTime;

    public FurnaceFuelBurnTimeEvent(ItemStack itemStack, int burnTime) {
        this.itemStack = itemStack;
        this.burnTime = burnTime;
    }

    public ItemStack getItemStack() { return itemStack; }
    public void setBurnTime(int burnTime) { this.burnTime = burnTime; }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.emi.trinkets;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Slot adapter used by mods that reference Trinkets' slot type. */
public class TrinketSlot {
    private final ItemStack stack;

    public TrinketSlot(ItemStack stack) {
        this.stack = stack;
    }

    public ItemStack getStack() {
        return stack;
    }

    public boolean isEnabled(Player player) {
        return true;
    }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

/** Item attribute modifier event. */
public class ItemAttributeModifierEvent extends Event {

    private final ItemStack stack;

    public ItemAttributeModifierEvent(ItemStack stack) {
        this.stack = stack;
    }

    public ItemStack getItemStack() {
        return stack;
    }
}

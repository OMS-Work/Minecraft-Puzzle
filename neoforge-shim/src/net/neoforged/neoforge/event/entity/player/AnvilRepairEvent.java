/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Fired after an anvil has repaired an item. */
public class AnvilRepairEvent extends PlayerEvent {

    private final ItemStack output;
    private final ItemStack left;
    private final ItemStack right;
    private float breakChance;

    public AnvilRepairEvent(Player player, ItemStack left, ItemStack right, ItemStack output, float breakChance) {
        super(player);
        this.left = left;
        this.right = right;
        this.output = output;
        this.breakChance = breakChance;
    }

    public ItemStack getOutput() { return output; }
    public ItemStack getLeft() { return left; }
    public ItemStack getRight() { return right; }
    public float getBreakChance() { return breakChance; }
    public void setBreakChance(float breakChance) { this.breakChance = breakChance; }
}

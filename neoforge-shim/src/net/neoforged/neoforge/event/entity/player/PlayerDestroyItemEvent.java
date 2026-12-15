/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Fired when a player destroys an item. */
public class PlayerDestroyItemEvent extends PlayerEvent {

    private final ItemStack original;
    private final InteractionHand hand;

    public PlayerDestroyItemEvent(Player player, ItemStack original, InteractionHand hand) {
        super(player);
        this.original = original;
        this.hand = hand;
    }

    public ItemStack getOriginal() { return original; }
    public InteractionHand getHand() { return hand; }
}

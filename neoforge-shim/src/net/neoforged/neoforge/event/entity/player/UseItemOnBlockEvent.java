/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Fired when a player uses an item on a block. */
public class UseItemOnBlockEvent extends PlayerEvent {

    private final InteractionHand hand;
    private final BlockPos pos;
    private final Direction facing;
    private final ItemStack itemStack;

    public UseItemOnBlockEvent(Player player, InteractionHand hand, BlockPos pos, Direction facing, ItemStack itemStack) {
        super(player);
        this.hand = hand;
        this.pos = pos;
        this.facing = facing;
        this.itemStack = itemStack;
    }

    public InteractionHand getHand() {
        return hand;
    }

    public BlockPos getPos() {
        return pos;
    }

    public Direction getFace() {
        return facing;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }
}

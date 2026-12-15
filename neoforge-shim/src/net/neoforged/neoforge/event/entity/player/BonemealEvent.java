/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Fired when bonemeal is about to be applied. */
public class BonemealEvent extends PlayerEvent {

    private final Level level;
    private final BlockPos pos;
    private final BlockState state;
    private final ItemStack stack;
    private boolean successful;

    public BonemealEvent(Player player, Level level, BlockPos pos, BlockState state, ItemStack stack) {
        super(player);
        this.level = level;
        this.pos = pos;
        this.state = state;
        this.stack = stack;
    }

    public Player getPlayer() { return getEntity(); }
    public Level getLevel() { return level; }
    public BlockPos getPos() { return pos; }
    public BlockState getState() { return state; }
    public ItemStack getStack() { return stack; }
    public boolean isValidBonemealTarget() { return true; }
    public boolean isSuccessful() { return successful; }
    public void setSuccessful(boolean successful) { this.successful = successful; }
}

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

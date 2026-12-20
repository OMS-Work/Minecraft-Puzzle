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

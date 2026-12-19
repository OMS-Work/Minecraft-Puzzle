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
package net.neoforged.neoforge.event;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.Event;

/** Fired when an anvil result is about to be computed. */
public class AnvilUpdateEvent extends Event {

    private final ItemStack left;
    private final ItemStack right;
    private final String name;
    private final Player player;
    private int materialCost;
    private ItemStack output;
    private long cost;

    public AnvilUpdateEvent(ItemStack left, ItemStack right, String name, int cost, Player player) {
        this.left = left;
        this.right = right;
        this.name = name;
        this.player = player;
        this.materialCost = cost;
        this.output = ItemStack.EMPTY;
        this.cost = cost;
    }

    public ItemStack getLeft() { return left; }
    public ItemStack getRight() { return right; }
    public ItemStack getOutput() { return output; }
    public String getName() { return name; }
    public Player getPlayer() { return player; }
    public int getMaterialCost() { return materialCost; }

    public void setOutput(ItemStack output) { this.output = output; }
    public void setMaterialCost(int materialCost) { this.materialCost = materialCost; }
    public void setCost(long cost) { this.cost = cost; }
}

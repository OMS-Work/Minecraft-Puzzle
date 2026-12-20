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
package net.neoforged.neoforge.items;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Slot that copies items into an item handler. */
public class ItemHandlerCopySlot extends Slot {

    private final IItemHandler handler;

    public ItemHandlerCopySlot(IItemHandler handler, int index, int x, int y) {
        super(handler instanceof net.minecraft.world.Container container ? container : null, index, x, y);
        this.handler = handler;
    }

    @Override
    public ItemStack getItem() {
        return handler.getStackInSlot(getContainerSlot());
    }

    @Override
    public ItemStack remove(int amount) {
        return handler.extractItem(getContainerSlot(), amount, false);
    }
}

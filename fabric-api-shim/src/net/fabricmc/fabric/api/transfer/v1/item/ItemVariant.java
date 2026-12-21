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
package net.fabricmc.fabric.api.transfer.v1.item;

import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** An item + components resource key. */
public interface ItemVariant extends TransferVariant<Item> {

    static ItemVariant blank() {
        return new SimpleItemVariant(ItemStack.EMPTY);
    }

    static ItemVariant of(ItemStack stack) {
        return new SimpleItemVariant(stack == null ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    static ItemVariant of(Item item) {
        return new SimpleItemVariant(new ItemStack(item));
    }

    static ItemVariant of(Item item, DataComponentPatch components) {
        ItemStack stack = new ItemStack(item);
        stack.applyComponents(components);
        return new SimpleItemVariant(stack);
    }

    default boolean matches(ItemStack stack) {
        if (stack == null || stack.isEmpty() || isBlank()) {
            return false;
        }
        return ItemStack.isSameItemSameComponents(toStack(), stack);
    }

    default Item getItem() {
        return toStack().getItem();
    }

    default Holder<Item> getRegistryEntry() {
        return toStack().getItemHolder();
    }

    default ItemStack toStack() {
        ItemStack stack = new ItemStack(getObject());
        stack.applyComponents(getComponents());
        return stack;
    }

    default ItemStack toStack(int count) {
        return toStack().copyWithCount(count);
    }

    @Override
    default ItemVariant withComponentChanges(DataComponentPatch changes) {
        ItemStack stack = toStack();
        stack.applyComponents(changes);
        return new SimpleItemVariant(stack);
    }
}

record SimpleItemVariant(ItemStack stack) implements ItemVariant {
    @Override
    public boolean isBlank() {
        return stack == null || stack.isEmpty();
    }

    @Override
    public Item getObject() {
        return isBlank() ? Items.AIR : stack.getItem();
    }

    @Override
    public DataComponentPatch getComponents() {
        return isBlank() ? DataComponentPatch.EMPTY : stack.getComponentsPatch();
    }

    @Override
    public DataComponentMap getComponentMap() {
        return isBlank() ? DataComponentMap.EMPTY : stack.getComponents();
    }
}

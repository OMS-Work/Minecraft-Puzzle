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
package net.neoforged.neoforge.registries;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** Item-specific deferred holder, matching NeoForge's type shape. */
public class DeferredItem<T extends Item> extends DeferredHolder<Item, T> implements ItemLike {

    public DeferredItem(ResourceKey<Item> key) {
        super(key);
    }

    public static <T extends Item> DeferredItem<T> createItem(ResourceLocation key) {
        return new DeferredItem<>(ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, key));
    }

    @Override
    public Item asItem() {
        T item = get();
        return item != null ? item : net.minecraft.world.item.Items.AIR;
    }

    public ItemStack toStack() {
        return new ItemStack(asItem());
    }

    public ItemStack toStack(int count) {
        return new ItemStack(asItem(), count);
    }
}

/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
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

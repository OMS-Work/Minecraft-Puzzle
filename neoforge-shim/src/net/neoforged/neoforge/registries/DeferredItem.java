/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

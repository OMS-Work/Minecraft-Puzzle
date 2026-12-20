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
package net.darkhax.bookshelf.common.api.registry.register;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;

import net.darkhax.bookshelf.common.api.data.loot.PoolTarget;
import net.darkhax.bookshelf.common.api.data.loot.modifiers.LootPoolAddition;

/**
 * Puzzle fallback for the Bookshelf loot-pool addition registrar record.
 */
public record RegisterLootPoolAdditions(String owner, RegisterFunc registerFunc) {

    public void add(PoolTarget target, ItemStack stack, int count) {
    }

    public void add(PoolTarget target, Item item, int count) {
    }

    public void add(ResourceKey<LootTable> table, int index, int hash, ItemStack stack, int count) {
    }

    public void add(ResourceLocation table, int index, int hash, ItemStack stack, int count) {
    }

    public void add(ResourceKey<LootTable> table, int index, int hash, Item item, int count) {
    }

    public void add(ResourceLocation table, int index, int hash, Item item, int count) {
    }

    public void add(PoolTarget target, LootPoolEntryContainer entry) {
    }

    public void add(ResourceKey<LootTable> table, int index, int hash, LootPoolEntryContainer entry) {
    }

    public void add(ResourceLocation table, int index, int hash, LootPoolEntryContainer entry) {
    }

    /**
     * Registrar callback for a single loot-pool addition.
     */
    public interface RegisterFunc {

        void register(ResourceLocation table, int index, int hash, LootPoolAddition addition);
    }
}

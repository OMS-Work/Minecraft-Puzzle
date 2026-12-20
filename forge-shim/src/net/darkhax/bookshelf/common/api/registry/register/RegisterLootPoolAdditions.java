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

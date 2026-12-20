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

import java.util.function.BiConsumer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * Puzzle fallback for the Bookshelf {@code RegisterItem} record.
 */
public record RegisterItem(String owner, BiConsumer<ResourceLocation, Item> registerFunc) {

    public void addBlock(net.minecraft.world.level.block.Block block) {
    }

    public void add(String id) {
    }

    public void add(String id, Item.Properties properties) {
    }

    public void add(String id, Item item) {
    }

    public void add(ResourceLocation id) {
    }

    public void add(ResourceLocation id, Item.Properties properties) {
    }

    public void add(ResourceLocation id, Item item) {
    }
}

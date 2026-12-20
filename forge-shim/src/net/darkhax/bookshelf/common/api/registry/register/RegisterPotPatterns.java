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

import java.util.Map;
import java.util.function.BiConsumer;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.DecoratedPotPattern;

/**
 * Puzzle fallback for the Bookshelf decorated-pot pattern registrar record.
 */
public record RegisterPotPatterns(
        String owner,
        Map<Item, ResourceKey<DecoratedPotPattern>> itemMap,
        BiConsumer<ResourceLocation, ResourceKey<DecoratedPotPattern>> registerFunc) {

    public ResourceKey<DecoratedPotPattern> add(String id) {
        return null;
    }

    public ResourceKey<DecoratedPotPattern> add(ResourceLocation id) {
        return null;
    }

    public void add(Item item, String id) {
    }

    public void add(Item item, ResourceLocation id) {
    }
}

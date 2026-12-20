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
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/**
 * Puzzle fallback for the Bookshelf item-tab registrar record.
 */
public record RegisterItemTab(
        String owner, BiConsumer<ResourceLocation, CreativeModeTab> registerFunc) {

    public void add(String id, Supplier<ItemStack> icon, CreativeModeTab.DisplayItemsGenerator generator) {
    }

    public void add(String id, Supplier<ItemStack> icon) {
    }

    public void add(String id, Consumer<CreativeModeTab.Builder> configurer) {
    }

    public void add(String id, CreativeModeTab tab) {
    }

    public Component title(String id) {
        return Component.literal(id);
    }
}

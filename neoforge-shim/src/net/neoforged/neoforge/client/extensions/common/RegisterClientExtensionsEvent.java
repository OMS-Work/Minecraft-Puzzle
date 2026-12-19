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
package net.neoforged.neoforge.client.extensions.common;

import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.Event;
import net.neoforged.neoforge.fluids.FluidType;

/** Client item/block/fluid extension registration event. */
public class RegisterClientExtensionsEvent extends Event {

    public void registerItem(IClientItemExtensions extensions, Item... items) {
        ClientExtensionsRegistry.registerItems(extensions, items);
    }

    @SuppressWarnings("unchecked")
    public void registerItem(IClientItemExtensions extensions, Holder<Item>... items) {
        ClientExtensionsRegistry.registerItemHolders(extensions, items);
    }

    public void registerBlock(IClientBlockExtensions extensions, Block... blocks) {
        ClientExtensionsRegistry.registerBlocks(extensions, blocks);
    }

    public void registerFluidType(IClientFluidTypeExtensions extensions, FluidType... types) {
        ClientExtensionsRegistry.registerFluidTypes(extensions, types);
    }

    @SuppressWarnings("unchecked")
    public void registerFluidType(IClientFluidTypeExtensions extensions, Holder<FluidType>... types) {
        ClientExtensionsRegistry.registerFluidTypeHolders(extensions, types);
    }
}

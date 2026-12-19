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

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidType;

/** Stores client extensions registered through {@link RegisterClientExtensionsEvent}. */
public final class ClientExtensionsRegistry {
    private static final Map<Item, IClientItemExtensions> ITEMS = new IdentityHashMap<>();
    private static final Map<Block, IClientBlockExtensions> BLOCKS = new IdentityHashMap<>();
    private static final Map<FluidType, IClientFluidTypeExtensions> FLUIDS = new IdentityHashMap<>();

    private ClientExtensionsRegistry() {
    }

    public static void registerItems(IClientItemExtensions extensions, Item... items) {
        if (extensions == null || items == null) {
            return;
        }
        for (Item item : items) {
            if (item != null) {
                ITEMS.put(item, extensions);
            }
        }
    }

    public static void registerItemHolders(IClientItemExtensions extensions, Holder<Item>... items) {
        if (extensions == null || items == null) {
            return;
        }
        for (Holder<Item> holder : items) {
            if (holder != null && holder.value() != null) {
                ITEMS.put(holder.value(), extensions);
            }
        }
    }

    public static void registerBlocks(IClientBlockExtensions extensions, Block... blocks) {
        if (extensions == null || blocks == null) {
            return;
        }
        for (Block block : blocks) {
            if (block != null) {
                BLOCKS.put(block, extensions);
            }
        }
    }

    public static void registerFluidTypes(IClientFluidTypeExtensions extensions, FluidType... types) {
        if (extensions == null || types == null) {
            return;
        }
        for (FluidType type : types) {
            if (type != null) {
                FLUIDS.put(type, extensions);
            }
        }
    }

    public static void registerFluidTypeHolders(IClientFluidTypeExtensions extensions, Holder<FluidType>... types) {
        if (extensions == null || types == null) {
            return;
        }
        for (Holder<FluidType> holder : types) {
            if (holder != null && holder.value() != null) {
                FLUIDS.put(holder.value(), extensions);
            }
        }
    }

    public static IClientItemExtensions item(Item item) {
        IClientItemExtensions extensions = item == null ? null : ITEMS.get(item);
        return extensions == null ? IClientItemExtensions.DEFAULT : extensions;
    }

    public static IClientBlockExtensions block(BlockState state) {
        IClientBlockExtensions extensions = state == null ? null : BLOCKS.get(state.getBlock());
        return extensions == null ? IClientBlockExtensions.DEFAULT : extensions;
    }

    public static IClientFluidTypeExtensions fluid(FluidType type) {
        IClientFluidTypeExtensions extensions = type == null ? null : FLUIDS.get(type);
        return extensions == null ? IClientFluidTypeExtensions.of(type) : extensions;
    }

    public static int itemCount() {
        return ITEMS.size();
    }

    public static int blockCount() {
        return BLOCKS.size();
    }

    public static int fluidCount() {
        return FLUIDS.size();
    }
}

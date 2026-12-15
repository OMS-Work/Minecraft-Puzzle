/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

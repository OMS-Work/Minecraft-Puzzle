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

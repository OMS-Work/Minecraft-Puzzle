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
package net.neoforged.neoforge.capabilities;

import net.neoforged.bus.api.Event;
import net.minecraft.world.level.block.Block;

public class RegisterCapabilitiesEvent extends Event {

    public <T, C> void registerEntity(EntityCapability<T, C> capability,
                                      net.minecraft.world.entity.EntityType<?> type,
                                      ICapabilityProvider<T, C, ?> provider) {
        EntityCapability.registerProvider(capability, type, provider);
    }

    private static final java.util.Map<EntityCapability<?, ?>,
            java.util.Map<net.minecraft.world.entity.EntityType<?>, ICapabilityProvider<?, ?, ?>>>
            ENTITY_PROVIDERS = new java.util.IdentityHashMap<>();

    public <T, C> void registerBlock(BlockCapability<T, C> capability, IBlockCapabilityProvider<T, C> provider,
                                     Block... blocks) {
        BlockCapability.registerProvider(capability, provider, blocks);
    }

    private static final java.util.Map<BlockCapability<?, ?>,
            java.util.Map<net.minecraft.world.level.block.entity.BlockEntityType<?>, ICapabilityProvider<?, ?, ?>>>
            BLOCK_ENTITY_PROVIDERS = new java.util.IdentityHashMap<>();
    private static final java.util.Map<ItemCapability<?, ?>,
            java.util.List<ICapabilityProvider<?, ?, ?>>> ITEM_PROVIDERS = new java.util.IdentityHashMap<>();

    public <T, C> void registerBlockEntity(BlockCapability<T, C> capability,
                                           net.minecraft.world.level.block.entity.BlockEntityType<?> type,
                                           ICapabilityProvider<T, C, ?> provider) {
        BLOCK_ENTITY_PROVIDERS.computeIfAbsent(capability, key -> new java.util.IdentityHashMap<>())
                .put(type, provider);
    }

    public <T, C> void registerItem(ItemCapability<T, C> capability, ICapabilityProvider<T, C, ?> provider,
                                    net.minecraft.world.level.ItemLike... items) {
        ItemCapability.registerProvider(capability, provider);
    }

    public <T, C> boolean isEntityRegistered(EntityCapability<T, C> capability,
                                             net.minecraft.world.entity.EntityType<?> type) {
        return capability.isRegistered(type);
    }

    public boolean isBlockRegistered(BlockCapability<?, ?> capability, Block block) {
        return BlockCapability.isRegistered(capability, block);
    }

    public void setProxyable(BlockCapability<?, ?> capability) {
    }

    public void setNonProxyable(BlockCapability<?, ?> capability) {
    }
}

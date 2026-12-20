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

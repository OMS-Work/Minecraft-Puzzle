/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

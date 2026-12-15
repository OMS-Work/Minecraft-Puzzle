/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.capabilities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Block capability token. */
public class BlockCapability<T, C> extends BaseCapability<T, C> {

    public BlockCapability() {
        super(null, null, null);
    }

    public BlockCapability(ResourceLocation id, Class<T> type, Class<C> contextType) {
        super(id, type, contextType);
    }

    public static BlockCapability<Object, Void> createVoid(ResourceLocation id, Class<?> type) {
        return new BlockCapability<>(id, (Class<Object>) type, Void.class);
    }

    public static BlockCapability<Object, Void> create(ResourceLocation id, Class<?> type) {
        return new BlockCapability<>(id, (Class<Object>) type, Void.class);
    }

    public static <T, C> BlockCapability<T, C> create(ResourceLocation id, Class<T> type, Class<C> contextType) {
        return new BlockCapability<>(id, type, contextType);
    }

    public static BlockCapability<Object, Void> createSided(ResourceLocation id, Class<?> type) {
        return new BlockCapability<>(id, (Class<Object>) type, Void.class);
    }

    private static final class Entry {
        final IBlockCapabilityProvider<Object, Object> provider;
        final Set<Block> blocks; // null = all blocks

        Entry(IBlockCapabilityProvider<Object, Object> provider, Set<Block> blocks) {
            this.provider = provider;
            this.blocks = blocks;
        }
    }

    private static final Map<BlockCapability<?, ?>, List<Entry>> PROVIDERS = new IdentityHashMap<>();

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T, C> void registerProvider(BlockCapability<T, C> capability,
                                               IBlockCapabilityProvider<T, C> provider,
                                               Block... blocks) {
        Set<Block> set = null;
        if (blocks != null && blocks.length > 0) {
            set = new java.util.HashSet<>();
            for (Block block : blocks) {
                set.add(block);
            }
        }
        PROVIDERS.computeIfAbsent(capability, k -> new ArrayList<>())
                .add(new Entry((IBlockCapabilityProvider<Object, Object>) (IBlockCapabilityProvider) provider, set));
    }

    public static boolean isRegistered(BlockCapability<?, ?> capability, Block block) {
        return PROVIDERS.containsKey(capability);
    }

    /** Sided query: NeoForge token context is Void for sided caps; mods pass the side here. */
    @Nullable
    public T getCapability(Level level, BlockPos pos, @Nullable Direction side) {
        return getCapability(level, pos, level.getBlockState(pos), level.getBlockEntity(pos), null);
    }

    /** Generic query with an explicit context. */
    @SuppressWarnings("unchecked")
    @Nullable
    public T getCapability(Level level, BlockPos pos, BlockState state, BlockEntity blockEntity, C context) {
        List<Entry> entries = PROVIDERS.get(this);
        if (entries == null) {
            return null;
        }
        Block block = state == null ? null : state.getBlock();
        for (Entry entry : entries) {
            if (entry.blocks != null && (block == null || !entry.blocks.contains(block))) {
                continue;
            }
            try {
                T result = (T) entry.provider.getCapability(level, pos, state, blockEntity, context);
                if (result != null) {
                    return result;
                }
            } catch (Throwable ignored) {
                // a provider throwing on a mismatched block/entity must not break the query chain
            }
        }
        return null;
    }
}

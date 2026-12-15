/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.extensions;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.BlockCapability;

/**
 * NeoForge adds these hooks to {@link BlockEntity} itself (via mixin + AT). Puzzle cannot rewrite
 * the vanilla class the same way, so the hooks live here as interface defaults and
 * {@code BlockEntityExtensionCompat} adds this interface to the vanilla class at runtime.
 */
public interface IBlockEntityExtension {

    /** Called when the block entity is added to a level (on place / on chunk load). */
    default void onLoad() {
    }

    /** Called when the block entity is unloaded with its chunk. */
    default void onChunkUnload() {
    }

    /** NeoForge helper; returns this block entity typed as itself. */
    @SuppressWarnings("unchecked")
    default BlockEntity getSelf() {
        return (BlockEntity) (Object) this;
    }

    /** Called when the block entity is removed so capability caches can be cleared. */
    default void invalidateCaps() {
    }

    /** Resolved lazily by mods; delegates to the block capability providers registered for this pos. */
    @SuppressWarnings("unchecked")
    default <T, C> T getCapability(BlockCapability<T, C> capability, C context) {
        Level level = getSelf().getLevel();
        if (level == null) {
            return null;
        }
        return capability.getCapability(level, getSelf().getBlockPos(),
                level.getBlockState(getSelf().getBlockPos()), getSelf(), context);
    }

    /** Convenience overload without a context. */
    default <T> T getCapability(BlockCapability<T, Void> capability) {
        return getCapability(capability, null);
    }
}

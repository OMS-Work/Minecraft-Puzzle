/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.extensions;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.BlockCapability;

import javax.annotation.Nullable;

/**
 * NeoForge counterpart: level-side block capability queries. Grafted onto vanilla Level by
 * {@code CapabilityExtensionCompat}.
 */
public interface ILevelExtension {

    default Level getSelf() {
        return (Level) (Object) this;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    default <T, C> T getCapability(BlockCapability<T, C> capability, BlockPos pos, @Nullable C context) {
        return capability.getCapability(getSelf(), pos, getSelf().getBlockState(pos),
                getSelf().getBlockEntity(pos), context);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    default <T, C> T getCapability(BlockCapability<T, C> capability, BlockPos pos) {
        return getCapability(capability, pos, null);
    }
}

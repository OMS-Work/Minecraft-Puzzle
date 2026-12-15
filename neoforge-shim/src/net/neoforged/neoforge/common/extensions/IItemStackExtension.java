/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.extensions;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.ItemCapability;

import javax.annotation.Nullable;

/**
 * NeoForge counterpart: item capability queries. Grafted onto vanilla ItemStack by
 * {@code CapabilityExtensionCompat}.
 */
public interface IItemStackExtension {

    @SuppressWarnings("unchecked")
    @Nullable
    default <T, C> T getCapability(ItemCapability<T, C> capability, @Nullable C context) {
        return capability.getCapability((ItemStack) (Object) this, context);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    default <T, C> T getCapability(ItemCapability<T, C> capability) {
        return getCapability(capability, null);
    }
}

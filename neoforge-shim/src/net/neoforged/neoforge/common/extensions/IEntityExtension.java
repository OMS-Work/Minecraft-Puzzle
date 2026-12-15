/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common.extensions;

import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.capabilities.EntityCapability;

import javax.annotation.Nullable;

/**
 * NeoForge counterpart: entity capability queries. Grafted onto vanilla Entity by
 * {@code CapabilityExtensionCompat}; default methods resolve against the registered providers.
 */
public interface IEntityExtension {

    default Entity getSelf() {
        return (Entity) (Object) this;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    default <T, C> T getCapability(EntityCapability<T, C> capability, @Nullable C context) {
        return capability.getCapability(getSelf(), context);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    default <T, C> T getCapability(EntityCapability<T, C> capability) {
        return getCapability(capability, null);
    }

    default boolean isAddedToLevel() {
        return getSelf().level() != null && !getSelf().isRemoved();
    }

    default void onAddedToLevel() {
    }

    default void onRemovedFromLevel() {
    }
}

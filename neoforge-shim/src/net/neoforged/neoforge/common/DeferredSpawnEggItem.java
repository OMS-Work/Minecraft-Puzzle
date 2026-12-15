/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.common;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.SpawnEggItem;

import java.util.function.Supplier;

/**
 * Spawn egg backed by a deferred entity type. The entity type is usually not registered yet when
 * the item is constructed, so every accessor resolves the supplier first instead of relying on the
 * (then null) type captured by the vanilla constructor.
 */
public class DeferredSpawnEggItem extends SpawnEggItem {

    private final Supplier<? extends EntityType<? extends Mob>> entityType;

    public DeferredSpawnEggItem(Supplier<? extends EntityType<? extends Mob>> entityType,
                                int backgroundColor, int highlightColor,
                                net.minecraft.world.item.Item.Properties properties) {
        super(resolve(entityType), backgroundColor, highlightColor, properties);
        this.entityType = entityType;
    }

    private static EntityType<? extends Mob> resolve(
            Supplier<? extends EntityType<? extends Mob>> supplier) {
        try {
            return supplier.get();
        } catch (Throwable failure) {
            return null;
        }
    }

    public Supplier<? extends EntityType<? extends Mob>> getEntityType() {
        return entityType;
    }

    @Override
    public FeatureFlagSet requiredFeatures() {
        EntityType<? extends Mob> type = resolve(entityType);
        return type != null ? type.requiredFeatures() : FeatureFlagSet.of();
    }


}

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
package net.neoforged.neoforge.common;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.SpawnEggItem;

import java.util.function.Supplier;

/** Spawn egg backed by a deferred entity type. */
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

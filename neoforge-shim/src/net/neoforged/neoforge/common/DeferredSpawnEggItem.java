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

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
package net.neoforged.neoforge.event.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

/** Fired while spawn placements are registered; mods may add or replace entries. */
public class RegisterSpawnPlacementsEvent extends Event implements IModBusEvent {

    public void register(EntityType<?> type, SpawnPlacementType placementType,
                         Heightmap.Types heightmap, SpawnPlacements.SpawnPredicate<?> predicate,
                         Operation operation) {
    }

    public void enable(EntityType<?> type) {
    }

    public void remove(EntityType<?> type) {
    }

    public enum Operation {
        REPLACE, ADD, REMOVE
    }
}

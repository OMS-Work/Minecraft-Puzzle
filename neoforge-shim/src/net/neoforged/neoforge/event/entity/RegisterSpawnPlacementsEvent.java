/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.player;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Fired when a player's spawn is set. */
public class PlayerSetSpawnEvent extends PlayerEvent {

    private final ResourceKey<Level> spawnLevel;
    private final BlockPos newSpawn;
    private final boolean forced;

    public PlayerSetSpawnEvent(Player player, ResourceKey<Level> spawnLevel, BlockPos newSpawn, boolean forced) {
        super(player);
        this.spawnLevel = spawnLevel;
        this.newSpawn = newSpawn;
        this.forced = forced;
    }

    public ResourceKey<Level> getSpawnLevel() {
        return spawnLevel;
    }

    public BlockPos getNewSpawn() {
        return newSpawn;
    }

    public boolean isForced() {
        return forced;
    }
}

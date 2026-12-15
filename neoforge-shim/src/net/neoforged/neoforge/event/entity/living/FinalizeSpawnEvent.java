/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforge.event.entity.living;

import com.mojang.datafixers.util.Either;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.ICancellableEvent;

/** Mob spawn finalisation event. */
public class FinalizeSpawnEvent extends MobSpawnEvent implements ICancellableEvent {

    private final MobSpawnType spawnType;
    private final Either<BlockEntity, Entity> spawner;
    private DifficultyInstance difficulty;
    private SpawnGroupData spawnData;

    public FinalizeSpawnEvent(Mob mob, ServerLevelAccessor level, double x, double y, double z,
                              DifficultyInstance difficulty, MobSpawnType spawnType, SpawnGroupData spawnData,
                              Either<BlockEntity, Entity> spawner) {
        super(mob, level, x, y, z);
        this.difficulty = difficulty;
        this.spawnType = spawnType;
        this.spawnData = spawnData;
        this.spawner = spawner;
    }

    public DifficultyInstance getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(DifficultyInstance difficulty) {
        this.difficulty = difficulty;
    }

    public MobSpawnType getSpawnType() {
        return spawnType;
    }

    public SpawnGroupData getSpawnData() {
        return spawnData;
    }

    public void setSpawnData(SpawnGroupData spawnData) {
        this.spawnData = spawnData;
    }

    public Either<BlockEntity, Entity> getSpawner() {
        return spawner;
    }

    public boolean isSpawnCancelled() {
        return isCanceled();
    }

    public void setSpawnCancelled(boolean cancel) {
        setCanceled(cancel);
    }
}

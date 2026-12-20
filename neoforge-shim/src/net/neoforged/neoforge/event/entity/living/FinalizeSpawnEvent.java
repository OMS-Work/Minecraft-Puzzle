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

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

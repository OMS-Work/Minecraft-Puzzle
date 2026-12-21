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
package net.minecraftforge.energy;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraftforge.common.util.INBTSerializable;

/** In-memory energy storage (Forge 1.21.1 EnergyStorage, net.minecraftforge.energy). */
public class EnergyStorage implements IEnergyStorage, INBTSerializable<Tag> {

    /** Energy currently held (raw FE units). */
    protected int energy;

    /** Maximum energy this storage can hold. */
    protected int capacity;

    /** Maximum energy accepted per receipt call; {@code <= 0} means receipt is disabled. */
    protected int maxReceive;

    /** Maximum energy extractable per extraction call; {@code <= 0} means extraction is disabled. */
    protected int maxExtract;

    /** Create a storage that can both receive and extract up to capacity. */
    public EnergyStorage(int capacity) {
        this(capacity, capacity, capacity, 0);
    }

    /** Create a storage with a fixed receive allowance. */
    public EnergyStorage(int capacity, int maxReceive) {
        this(capacity, maxReceive, maxReceive, 0);
    }

    /** Create a storage with separate receive and extract allowances. */
    public EnergyStorage(int capacity, int maxReceive, int maxExtract) {
        this(capacity, maxReceive, maxExtract, 0);
    }

    /** Full constructor. */
    public EnergyStorage(int capacity, int maxReceive, int maxExtract, int energy) {
        this.capacity = capacity;
        this.maxReceive = maxReceive;
        this.maxExtract = maxExtract;
        this.energy = Math.max(0, Math.min(capacity, energy));
    }

    @Override
    public int receiveEnergy(int maxReceive, boolean simulate) {
        if (!canReceive()) {
            return 0;
        }
        int accepted = Math.min(Math.min(capacity - energy, this.maxReceive), maxReceive);
        if (accepted < 0) {
            accepted = 0;
        }
        if (!simulate) {
            energy += accepted;
        }
        return accepted;
    }

    @Override
    public int extractEnergy(int maxExtract, boolean simulate) {
        if (!canExtract()) {
            return 0;
        }
        int accepted = Math.min(Math.min(energy, this.maxExtract), maxExtract);
        if (accepted < 0) {
            accepted = 0;
        }
        if (!simulate) {
            energy -= accepted;
        }
        return accepted;
    }

    @Override
    public int getEnergyStored() {
        return energy;
    }

    @Override
    public int getMaxEnergyStored() {
        return capacity;
    }

    @Override
    public boolean canExtract() {
        return maxExtract > 0;
    }

    @Override
    public boolean canReceive() {
        return maxReceive > 0;
    }

    @Override
    public Tag serializeNBT(HolderLookup.Provider registries) {
        return IntTag.valueOf(energy);
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider registries, Tag tag) {
        if (!(tag instanceof NumericTag numeric)) {
            throw new IllegalArgumentException(
                    "Can not deserialize to an instance that isn't the default implementation");
        }
        energy = Math.max(0, Math.min(capacity, numeric.getAsInt()));
    }

    /**
     * Persist the full storage state (capacity, receive/extract allowances and held energy) into
     * an archive CompoundTag. This is the on-disk save round-trip: a fresh storage reconstructed
     * through {@link #restoreArchiveNBT} carries the same limits and energy, unlike the bare
     * {@link #serializeNBT} which only round-trips the current energy.
     */
    public CompoundTag saveArchiveNBT(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Capacity", capacity);
        tag.putInt("MaxReceive", maxReceive);
        tag.putInt("MaxExtract", maxExtract);
        tag.putInt("Energy", energy);
        return tag;
    }

    /** Reconstruct a storage from the archive tag written by {@link #saveArchiveNBT}. */
    public static EnergyStorage restoreArchiveNBT(HolderLookup.Provider registries, Tag tag) {
        if (!(tag instanceof CompoundTag compound)) {
            throw new IllegalArgumentException("energy archive tag must be a CompoundTag");
        }
        int capacity = compound.getInt("Capacity");
        int maxReceive = compound.getInt("MaxReceive");
        int maxExtract = compound.getInt("MaxExtract");
        int energy = compound.getInt("Energy");
        return new EnergyStorage(capacity, maxReceive, maxExtract, energy);
    }
}

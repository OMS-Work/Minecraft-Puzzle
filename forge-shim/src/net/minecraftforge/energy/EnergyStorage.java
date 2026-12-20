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
package net.minecraftforge.energy;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraftforge.common.util.INBTSerializable;

/**
 * In-memory energy storage (Forge 1.21.1 {@code EnergyStorage}, {@code net.minecraftforge.energy}).
 *
 * <p>Semantics mirror the real Forge class: receipt is capped by free capacity, the per-tick
 * {@code maxReceive} allowance and the requested amount; extraction is capped by stored energy,
 * {@code maxExtract} and the request. A non-positive {@code maxReceive} disables receipt, and a
 * non-positive {@code maxExtract} disables extraction. The initial energy is clamped to
 * {@code [0, capacity]}. NBT round-trip persists only the stored energy as an {@link IntTag},
 * matching the reference wire format.</p>
 */
public class EnergyStorage implements IEnergyStorage, INBTSerializable<Tag> {

    /** Energy currently held (raw FE units). */
    protected int energy;

    /** Maximum energy this storage can hold. */
    protected int capacity;

    /** Maximum energy accepted per receipt call; {@code <= 0} means receipt is disabled. */
    protected int maxReceive;

    /** Maximum energy extractable per extraction call; {@code <= 0} means extraction is disabled. */
    protected int maxExtract;

    /**
     * Create a storage that can both receive and extract up to {@code capacity}.
     *
     * @param capacity maximum stored energy and the default receive/extract allowance
     */
    public EnergyStorage(int capacity) {
        this(capacity, capacity, capacity, 0);
    }

    /**
     * Create a storage with a fixed receive allowance.
     *
     * @param capacity   maximum stored energy
     * @param maxReceive maximum energy accepted per receipt call
     */
    public EnergyStorage(int capacity, int maxReceive) {
        this(capacity, maxReceive, maxReceive, 0);
    }

    /**
     * Create a storage with separate receive and extract allowances.
     *
     * @param capacity   maximum stored energy
     * @param maxReceive maximum energy accepted per receipt call
     * @param maxExtract maximum energy extractable per extraction call
     */
    public EnergyStorage(int capacity, int maxReceive, int maxExtract) {
        this(capacity, maxReceive, maxExtract, 0);
    }

    /**
     * Full constructor.
     *
     * @param capacity   maximum stored energy
     * @param maxReceive maximum energy accepted per receipt call
     * @param maxExtract maximum energy extractable per extraction call
     * @param energy     initial stored energy (clamped to {@code [0, capacity]})
     */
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
}

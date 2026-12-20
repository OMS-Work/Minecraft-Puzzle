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

/**
 * Energy capability surface (Forge 1.21.1 {@code IEnergyStorage},
 * {@code net.minecraftforge.energy}).
 *
 * <p>Mirrors the real Forge contract: {@link #receiveEnergy(int, boolean)} and
 * {@link #extractEnergy(int, boolean)} return the amount accepted (or hypothetically accepted when
 * {@code simulate} is true); {@code canReceive} / {@code canExtract} gate whether the storage
 * accepts incoming or outgoing energy at all. Energy amounts are raw Forge FE units; this lane
 * does not model any energy conversion between mods.</p>
 */
public interface IEnergyStorage {

    /**
     * Add energy to the storage.
     *
     * @param maxReceive maximum amount to receive
     * @param simulate   when true, compute the hypothetical receipt without mutating stored energy
     * @return the amount actually (or hypothetically) received
     */
    int receiveEnergy(int maxReceive, boolean simulate);

    /**
     * Remove energy from the storage.
     *
     * @param maxExtract maximum amount to extract
     * @param simulate   when true, compute the hypothetical extraction without mutating stored energy
     * @return the amount actually (or hypothetically) extracted
     */
    int extractEnergy(int maxExtract, boolean simulate);

    /** The energy currently stored. */
    int getEnergyStored();

    /** The maximum amount this storage can hold. */
    int getMaxEnergyStored();

    /** Whether this storage can have energy extracted out of it. */
    boolean canExtract();

    /** Whether this storage can receive incoming energy. */
    boolean canReceive();
}

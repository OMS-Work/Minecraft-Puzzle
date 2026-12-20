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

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
package net.neoforged.neoforge.common;

import java.util.function.Supplier;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

/** Runtime helpers for NeoForge members we inject into vanilla classes. */
public final class PuzzleBlockHelpers {

    private PuzzleBlockHelpers() {
    }

    /** NeoForge's {@code lootFrom(Supplier<LootTable>)} keeps the supplier; vanilla stores a resource key and loot tables are a dynamic registry that is not loaded during block registration. */
    public static ResourceKey<LootTable> lootKey(Supplier<?> supplier) {
        return null;
    }
}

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
package net.neoforged.fml.util.thread;

/** Which logical side the current thread is effectively running on. Mods compare the result with {@code LogicalSide.CLIENT}/{@code SERVER}, so the return type is NeoForge's enum, not ours. */
public final class EffectiveSide {

    private EffectiveSide() {
    }

    public static net.neoforged.fml.LogicalSide get() {
        return isClient() ? net.neoforged.fml.LogicalSide.CLIENT : net.neoforged.fml.LogicalSide.SERVER;
    }

    public static boolean isClient() {
        return "client".equals(System.getProperty("puzzle.side"));
    }
}

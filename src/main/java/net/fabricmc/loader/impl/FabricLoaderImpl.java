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
package net.fabricmc.loader.impl;

import net.fabricmc.loader.api.FabricLoader;

/** Abstract loader base: mods cast {@code FabricLoader.getInstance()} to this type, so Puzzle's shim extends it while keeping the actual implementation in the shim. */
public abstract class FabricLoaderImpl implements FabricLoader {

    protected FabricLoaderImpl() {
    }

    private static final net.fabricmc.loader.impl.game.GameProvider GAME_PROVIDER =
            new net.fabricmc.loader.impl.game.GameProvider() {
            };

    public net.fabricmc.loader.impl.game.GameProvider getGameProvider() {
        return GAME_PROVIDER;
    }
}

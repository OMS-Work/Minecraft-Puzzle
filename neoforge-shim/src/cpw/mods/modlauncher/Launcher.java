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
package cpw.mods.modlauncher;

import cpw.mods.modlauncher.api.IModuleLayerManager;
import java.util.Optional;

/** Minimal stand-in for ModLauncher's launcher singleton. Puzzle is not ModLauncher, so layer probes report empty; mods that only feature-detect (early window hacks, workarounds) stay functional. */
public final class Launcher {
    public static final Launcher INSTANCE = new Launcher();

    private Launcher() {
    }

    public Optional<IModuleLayerManager> findLayerManager() {
        return Optional.empty();
    }

    public Optional<Object> findLayer(IModuleLayerManager.Layer layer) {
        return Optional.empty();
    }
}

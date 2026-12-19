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
package net.fabricmc.loader.launch.common;

import net.fabricmc.loader.api.MappingResolver;

/** Pre-1.21 Fabric Loader exposed its launcher through this package. Older mods still link against it, so forward to the current implementation. */
public final class FabricLauncherBase {

    private FabricLauncherBase() {
    }

    public static MappingResolver getMappingResolver() {
        return net.fabricmc.loader.impl.launch.FabricLauncherBase.getMappingResolver();
    }

    public static boolean isDevelopmentEnvironment() {
        return false;
    }

    private static final FabricLauncher LAUNCHER = new FabricLauncher() {
        @Override
        public MappingResolver getMappingResolver() {
            return FabricLauncherBase.getMappingResolver();
        }
    };

    public static FabricLauncher getLauncher() {
        return LAUNCHER;
    }
}

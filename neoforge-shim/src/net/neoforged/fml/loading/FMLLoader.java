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
package net.neoforged.fml.loading;

import net.neoforged.api.distmarker.Dist;

/** Minimal NeoForge loader entry points used for environment probes in mixin plugins. */
public final class FMLLoader {
    private FMLLoader() {
    }

    public static Dist getDist() {
        return FMLEnvironment.dist;
    }

    public static boolean isProduction() {
        return FMLEnvironment.production;
    }

    private static volatile java.util.List<String> MOD_IDS = java.util.List.of();

    public static void setModIds(java.util.List<String> ids) {
        if (ids == null) {
            MOD_IDS = java.util.List.of();
            return;
        }
        java.util.LinkedHashSet<String> filtered = new java.util.LinkedHashSet<>();
        for (String id : ids) {
            if (id != null && !id.isEmpty()) {
                filtered.add(id);
            }
        }
        MOD_IDS = java.util.List.copyOf(filtered);
    }

    public static java.util.List<String> modIds() {
        return MOD_IDS;
    }

    private static volatile java.util.Map<String, String> MOD_PATHS = java.util.Map.of();

    public static void setModPaths(java.util.Map<String, String> paths) {
        MOD_PATHS = paths == null ? java.util.Map.of() : new java.util.LinkedHashMap<>(paths);
    }

    public static String modPath(String id) {
        return MOD_PATHS.get(id);
    }

    public static java.util.Map<String, String> modPaths() {
        return MOD_PATHS;
    }

    public static java.nio.file.Path getGameDir() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir();
    }

    public static java.nio.file.Path getGamePath() {
        return getGameDir();
    }

    public static java.nio.file.Path getConfigDir() {
        return getGameDir().resolve("config");
    }

    public static java.nio.file.Path getModsDir() {
        return getGameDir().resolve("mods");
    }

    public static LoadingModList getLoadingModList() {
        return LoadingModList.INSTANCE;
    }
}

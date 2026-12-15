/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

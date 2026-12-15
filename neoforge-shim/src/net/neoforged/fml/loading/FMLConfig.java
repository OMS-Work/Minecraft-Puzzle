/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.loading;

/** Minimal FMLConfig accessor: mods only query profile flags such as version checking. */
public final class FMLConfig {

    private FMLConfig() {
    }

    public enum ConfigValue {
        EARLY_WINDOW_CONTROL,
        VERSION_CHECK,
        DISABLE_CONFIG_MENU,
        DEBUG_BRANCH,
        DEBUG_FORGE,
        DEBUG_MC,
        DEBUG_MCP,
        DEBUG_ROUTES,
        DEBUG_PROFILER,
        DEBUG_LOGGING,
        GAME_DIR,
        CONFIG_DIR,
        INSTALL_VERSION
    }

    public static String defaultConfigPath() {
        return "config/fml.toml";
    }

    public static boolean getBoolConfigValue(ConfigValue value) {
        return value == ConfigValue.EARLY_WINDOW_CONTROL;
    }

    public static String getStringConfigValue(ConfigValue value) {
        return getGameDir(value);
    }

    private static String getGameDir(ConfigValue value) {
        if (value == ConfigValue.GAME_DIR) {
            return System.getProperty("puzzle.gameDir", ".");
        }
        if (value == ConfigValue.CONFIG_DIR) {
            return System.getProperty("puzzle.gameDir", ".") + "/config";
        }
        return "";
    }
}

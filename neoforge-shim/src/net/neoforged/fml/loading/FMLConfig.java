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

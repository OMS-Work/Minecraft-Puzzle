/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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

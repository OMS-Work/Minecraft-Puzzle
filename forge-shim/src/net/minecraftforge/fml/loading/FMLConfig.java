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
package net.minecraftforge.fml.loading;

import java.util.List;

/** Minimal FML launcher config surface (defaults only; puzzle has no fml.toml). */
public class FMLConfig {

    public enum ConfigValue {
        EARLY_WINDOW_CONTROL,
        MAX_THREADS,
        VERSION_CHECK,
        DEFAULT_CONFIG_PATH,
        DISABLE_OPTIMIZED_DFU,
        EARLY_WINDOW_PROVIDER,
        EARLY_WINDOW_WIDTH,
        EARLY_WINDOW_HEIGHT,
        EARLY_WINDOW_FBSCALE,
        EARLY_WINDOW_MAXIMIZED,
        EARLY_WINDOW_SKIP_GL_VERSIONS,
        EARLY_WINDOW_SQUIR,
        EARLY_WINDOW_SHOW_CPU,
        EARLY_WINDOW_LOG_HELP_MSG;

        @SuppressWarnings("unchecked")
        public <T> void updateValue(Object config, T value) {
        }
    }

    public static void load() {
    }

    public static String getConfigValue(ConfigValue value) {
        if (value == ConfigValue.VERSION_CHECK) {
            return "false";
        }
        if (value == ConfigValue.DEFAULT_CONFIG_PATH) {
            return "config/fml.toml";
        }
        if (value == ConfigValue.MAX_THREADS) {
            return "0";
        }
        return "";
    }

    public static boolean getBoolConfigValue(ConfigValue value) {
        String raw = getConfigValue(value);
        return "true".equalsIgnoreCase(raw);
    }

    public static int getIntConfigValue(ConfigValue value) {
        try {
            return Integer.parseInt(getConfigValue(value));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    public static <A> List<A> getListConfigValue(ConfigValue value) {
        return List.of();
    }

    public static <T> void updateConfig(ConfigValue value, T valueToSet) {
    }

    public static String defaultConfigPath() {
        return "config/fml.toml";
    }
}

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

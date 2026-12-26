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
package net.neoforged.fml.config;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Read-only NeoForge config views backed by {@link ConfigTracker}. */
public final class ModConfigs {
    public ModConfigs() {
    }

    public static List<ModConfig> getModConfigs(String modId) {
        return ConfigTracker.INSTANCE.getModConfigs(modId);
    }

    public static List<String> getConfigFileNames(String modId, ModConfig.Type type) {
        List<ModConfig> configs = ConfigTracker.INSTANCE.getModConfigs(modId);
        synchronized (configs) {
            return configs.stream()
                    .filter(config -> config.getType() == type)
                    .map(ModConfig::getFileName)
                    .collect(Collectors.toList());
        }
    }

    public static Set<ModConfig> getConfigSet(ModConfig.Type type) {
        return ConfigTracker.INSTANCE.getConfigSet(type);
    }

    public static Map<String, ModConfig> getFileMap() {
        return ConfigTracker.INSTANCE.getFileMap();
    }
}

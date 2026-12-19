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

import net.neoforged.fml.ModContainer;

/** Tracks loaded configs; Puzzle keeps configs in memory for now. */
public final class ConfigTracker {

    public static final ConfigTracker INSTANCE = new ConfigTracker();

    /** Referenced reflectively by moonlight's ConfigHacks.replaceStaticField(ConfigTracker.class, "LOGGER", ...). */
    public static org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("ConfigTracker");

    public ModConfig registerConfig(ModConfig.Type type, IConfigSpec spec, ModContainer container, String fileName) {
        return new ModConfig(type, spec, container.getModId(), fileName, new java.util.concurrent.locks.ReentrantLock());
    }

    public ModConfig registerConfig(ModConfig.Type type, IConfigSpec spec, ModContainer container) {
        return registerConfig(type, spec, container, null);
    }

    public ModConfig registerConfig(ModConfig.Type type, IConfigSpec spec, String modId, String fileName) {
        return new ModConfig(type, spec, modId, fileName, new java.util.concurrent.locks.ReentrantLock());
    }

    /** Called by NeoForge/moonlight during config loading; Puzzle keeps configs in memory. */
    public void loadConfigs(ModConfig.Type type, java.nio.file.Path configDir) {
    }

    public void loadConfigs(ModConfig.Type type, java.nio.file.Path configDir, java.nio.file.Path configFile) {
    }

    public ModConfig registerConfig(ModConfig.Type type, IConfigSpec spec, String fileName) {
        return registerConfig(type, spec, (String) null, fileName);
    }
}

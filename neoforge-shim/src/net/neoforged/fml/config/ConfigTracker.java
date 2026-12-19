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

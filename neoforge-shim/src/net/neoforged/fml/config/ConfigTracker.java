/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

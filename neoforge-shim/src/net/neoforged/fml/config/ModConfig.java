/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.config;

public final class ModConfig {

    private final Type type;

    /** Present for binary compatibility; NeoForge exposes the currently loaded config here. */
    public LoadedConfig loadedConfig;

    /** Legacy view expected by ForgeConfigAPIPort-based code. */
    public net.minecraftforge.fml.config.ModConfig modConfig;
    private final IConfigSpec spec;
    private final String modId;
    private final String fileName;

    public ModConfig(Type type, IConfigSpec spec, String modId, String fileName,
                     java.util.concurrent.locks.ReentrantLock lock) {
        this.type = type;
        this.spec = spec;
        this.modId = modId;
        this.fileName = fileName;
    }

    /** Reflection target used by mods (for example moonlight) that wrap the loaded config. */
    public void setConfig(LoadedConfig config, java.util.function.Function<ModConfig, LoadedConfig> loader) {
        this.loadedConfig = loader != null ? loader.apply(this) : config;
    }

    public void setConfig(LoadedConfig config, java.util.function.Consumer<ModConfig> listener) {
        this.loadedConfig = config;
        if (listener != null) {
            listener.accept(this);
        }
    }

    public Type getType() {
        return type;
    }

    public IConfigSpec getSpec() {
        return spec;
    }

    public String getModId() {
        return modId;
    }

    public String getFileName() {
        return fileName;
    }

    public java.nio.file.Path getFullPath() {
        return java.nio.file.Path.of(System.getProperty("puzzle.gameDir", "."),
                "config", modId + "-" + fileName + ".toml");
    }

    public enum Type {

        COMMON,
        CLIENT,
        SERVER,
        STARTUP;

        public String extension() {
            return switch (this) {
                case COMMON -> "common";
                case CLIENT -> "client";
                case SERVER -> "server";
                case STARTUP -> "startup";
            };
        }
    }
}

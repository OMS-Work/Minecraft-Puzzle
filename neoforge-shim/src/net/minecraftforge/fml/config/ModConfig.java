/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.minecraftforge.fml.config;

/**
 * Legacy Forge config type: several Fabric/ForgeConfigAPIPort code paths still reference
 * {@code net.minecraftforge.fml.config.ModConfig}, so a compatible surface is provided.
 */
public class ModConfig {

    public enum Type {
        COMMON,
        CLIENT,
        SERVER,
        STARTUP;

        public String extension() {
            return name().toLowerCase();
        }
    }

    private final Type type;
    private final String modId;
    private final String fileName;

    public ModConfig(Type type, String modId, String fileName) {
        this.type = type;
        this.modId = modId;
        this.fileName = fileName;
    }

    public Type getType() {
        return type;
    }

    public String getModId() {
        return modId;
    }

    public String getFileName() {
        return fileName;
    }

    public String extension() {
        return type == null ? "common" : type.extension();
    }
}

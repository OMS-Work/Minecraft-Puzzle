/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.config;

/** Minimal NeoForge LoadedConfig surface. */
public class LoadedConfig {

    private final net.minecraftforge.common.ForgeConfigSpec spec; // unused placeholder
    private final Object data;
    private final java.nio.file.Path path;

    public LoadedConfig(com.electronwill.nightconfig.core.CommentedConfig config,
                        java.nio.file.Path path, ModConfig modConfig) {
        this.data = config;
        this.path = path;
        this.spec = null;
    }

    public LoadedConfig(Object data) {
        this.data = data;
        this.path = null;
        this.spec = null;
    }

    public java.nio.file.Path path() {
        return path;
    }

    public Object getConfigData() {
        return data;
    }
}

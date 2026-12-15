/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.nio.file.Path;

/** NeoForge answers for GlitchCore's environment stubs. */
public final class GlitchCoreBridge {

    private GlitchCoreBridge() {
    }

    public static boolean isClient() {
        return "client".equals(System.getProperty("puzzle.side"));
    }

    public static Path configPath() {
        return Path.of(System.getProperty("puzzle.gameDir", ".")).toAbsolutePath().resolve("config");
    }

    public static boolean isModLoaded(String modId) {
        try {
            Class<?> modList = Class.forName("net.neoforged.fml.ModList", true,
                    GlitchCoreBridge.class.getClassLoader());
            Object instance = modList.getMethod("get").invoke(null);
            return Boolean.TRUE.equals(modList.getMethod("isLoaded", String.class)
                    .invoke(instance, modId));
        } catch (Throwable failure) {
            return false;
        }
    }
}

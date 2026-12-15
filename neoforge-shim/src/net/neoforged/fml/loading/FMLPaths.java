/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.fml.loading;

import java.nio.file.Files;
import java.nio.file.Path;

/** Minimal FMLPaths: resolves game-relative directories against Puzzle's game directory. */
public enum FMLPaths {

    GAMEDIR("."),
    MODSDIR("mods"),
    CONFIGDIR("config"),
    FMLCONFIG("config/fml.toml");

    private final String relative;

    FMLPaths(String relative) {
        this.relative = relative;
    }

    public Path relative() {
        return Path.of(relative);
    }

    public Path get() {
        Path gameDir = Path.of(System.getProperty("puzzle.gameDir", "."));
        Path resolved = "." .equals(relative) ? gameDir : gameDir.resolve(relative);
        try {
            if (!relative.endsWith(".toml")) {
                Files.createDirectories(resolved);
            }
        } catch (Exception ignored) {
        }
        return resolved;
    }

    public static Path getOrCreateGameRelativePath(Path path) {
        Path resolved = Path.of(System.getProperty("puzzle.gameDir", ".")).resolve(path);
        try {
            Files.createDirectories(resolved);
        } catch (Exception ignored) {
        }
        return resolved;
    }

    public static void loadAbsolutePaths(Path path) {
        // Puzzle resolves paths lazily; nothing to precompute.
    }
}

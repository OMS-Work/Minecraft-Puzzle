/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.adapter;

import java.nio.file.Path;

/** Everything an adapter may need while preparing a mod. */
public record AdapterContext(Path gameJar, Path gameDir, Path cacheDir, String minecraftVersion) {

    public Path mappingsDir() {
        return gameDir.resolve(".puzzle").resolve("mappings");
    }

    public Path mojangMappings() {
        return mappingsDir().resolve("client-" + minecraftVersion + ".txt");
    }
}

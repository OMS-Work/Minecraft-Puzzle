/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.adapter;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** A mod as Puzzle sees it: one format-independent record produced by an adapter. {@code jar} points at the jar that should be put on the class path (already remapped if needed). */
public record ModDescriptor(String id,
                            String version,
                            String name,
                            Platform platform,
                            Path jar,
                            Map<String, List<String>> entrypoints,
                            Map<String, String> depends,
                            List<String> mixins,
                            List<String> warnings,
                            String description) {

    public List<String> entrypoints(String kind) {
        return entrypoints.getOrDefault(kind, List.of());
    }
}

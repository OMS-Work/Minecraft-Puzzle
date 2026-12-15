/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.api;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public record ModInfo(String id, String version, String name, String platform, Path path,
                      Map<String, List<String>> entrypoints, Map<String, String> depends) {

    public List<String> entrypoints(String kind) {
        return entrypoints.getOrDefault(kind, List.of());
    }
}

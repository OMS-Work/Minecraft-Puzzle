/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.boot.plan;

import java.nio.file.Path;
import java.util.List;

/** Immutable snapshot of the stage-2 launch configuration parsed from CLI options. */
public record BootstrapContext(
        Path gameJar,
        Path modsDir,
        Path gameDir,
        String mainClass,
        String target,
        String mcVersion,
        List<String> gameArgs) {
}

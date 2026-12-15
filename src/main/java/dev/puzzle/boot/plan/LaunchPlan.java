/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.boot.plan;

import dev.puzzle.adapter.ModDescriptor;
import java.net.URL;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/** Result of the planning phase: everything the bootstrap needs to run the game. */
public record LaunchPlan(
        BootstrapContext context,
        List<URL> urls,
        Set<String> localClasses,
        List<ModDescriptor> mods,
        List<Path> nested,
        List<String> mixinConfigs,
        long discoveryMs) {
}

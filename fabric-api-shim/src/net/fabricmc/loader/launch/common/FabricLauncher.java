/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.launch.common;

import net.fabricmc.loader.api.MappingResolver;

/** Pre-1.21 launcher handle; older mods only call {@link #getMappingResolver()}. */
public interface FabricLauncher {

    MappingResolver getMappingResolver();
}

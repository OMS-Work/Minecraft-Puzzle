/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.launch.common;

import net.fabricmc.loader.api.MappingResolver;

/**
 * Pre-1.21 Fabric Loader exposed its launcher through this package. Older mods still link against
 * it, so forward to the current implementation.
 */
public final class FabricLauncherBase {

    private FabricLauncherBase() {
    }

    public static MappingResolver getMappingResolver() {
        return net.fabricmc.loader.impl.launch.FabricLauncherBase.getMappingResolver();
    }

    public static boolean isDevelopmentEnvironment() {
        return false;
    }

    private static final FabricLauncher LAUNCHER = new FabricLauncher() {
        @Override
        public MappingResolver getMappingResolver() {
            return FabricLauncherBase.getMappingResolver();
        }
    };

    public static FabricLauncher getLauncher() {
        return LAUNCHER;
    }
}

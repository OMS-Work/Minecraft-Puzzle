/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.impl.launch;

/** Minimal FabricLauncher surface used by loader-aware mixin plugins. */
public interface FabricLauncher {

    String getTargetNamespace();

    boolean isDevelopment();

    ClassLoader getClassLoader();

    java.util.List<java.nio.file.Path> getClassPath();

    default void addToClassPath(java.nio.file.Path path, String... allowedPrefixes) {
    }

    default void addToClassPath(java.nio.file.Path path) {
    }
}

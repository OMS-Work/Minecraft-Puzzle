/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.impl.game;

/** Minimal game provider surface referenced by mods. */
public interface GameProvider {

    default String getRawGameVersion() {
        return "1.21.1";
    }

    default String getNormalizedGameVersion() {
        return getRawGameVersion();
    }

    default boolean isDevelopment() {
        return false;
    }

    default java.nio.file.Path getLaunchDirectory() {
        return java.nio.file.Path.of(".").toAbsolutePath();
    }
}

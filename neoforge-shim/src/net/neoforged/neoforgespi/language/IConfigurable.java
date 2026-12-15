/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforgespi.language;

import java.util.Optional;

/** Mod/file metadata element accessor (NeoForge SPI). */
public interface IConfigurable {
    default Optional<Object> getConfigElement(String... path) {
        return Optional.empty();
    }
}

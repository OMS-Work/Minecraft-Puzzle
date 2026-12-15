/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforgespi.locating;

import java.nio.file.Path;

import net.neoforged.neoforgespi.language.ModFileScanData;

/** Mod file descriptor. */
public interface IModFile {

    String getFileName();

    default ModFileScanData getScanResult() {
        return new ModFileScanData();
    }

    /** Resolves a resource inside the mod file (NeoForge uses a path array). */
    default Path findResource(String... path) {
        // Never null: NeoForge's contract returns a resolvable (if absent) path and callers wrap it
        // with Optional.of, so a null would turn into an NPE inside mod code.
        return Path.of("").toAbsolutePath().resolve(String.join("/", path));
    }

    /** Shared no-op mod file used when no real descriptor is available. */
    IModFile EMPTY = new IModFile() {
        @Override
        public String getFileName() {
            return "";
        }
    };
}

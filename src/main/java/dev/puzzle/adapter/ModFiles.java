/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.adapter;

import java.nio.file.Path;
import java.util.Locale;

/** Recognises mod archives accepted from the mods directory. */
public final class ModFiles {

    /** Canonical extension of Minecraft Puzzle's native PulMod format. */
    public static final String NATIVE_EXTENSION = ".PulMod";

    private ModFiles() {
    }

    /** True for a PulMod archive or a legacy .jar archive. */
    public static boolean isModArchive(Path path) {
        return isModArchiveName(path == null || path.getFileName() == null
                ? "" : path.getFileName().toString());
    }

    public static boolean isModArchiveName(String name) {
        if (name == null) {
            return false;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".jar") || lower.endsWith(".pulmod");
    }
}

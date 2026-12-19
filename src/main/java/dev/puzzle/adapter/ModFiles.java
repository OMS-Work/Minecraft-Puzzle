/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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

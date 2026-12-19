/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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

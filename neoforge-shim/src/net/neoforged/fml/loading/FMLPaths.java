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
package net.neoforged.fml.loading;

import java.nio.file.Files;
import java.nio.file.Path;

/** Minimal FMLPaths: resolves game-relative directories against Puzzle's game directory. */
public enum FMLPaths {

    GAMEDIR("."),
    MODSDIR("mods"),
    CONFIGDIR("config"),
    FMLCONFIG("config/fml.toml");

    private final String relative;

    FMLPaths(String relative) {
        this.relative = relative;
    }

    public Path relative() {
        return Path.of(relative);
    }

    public Path get() {
        Path gameDir = Path.of(System.getProperty("puzzle.gameDir", "."));
        Path resolved = "." .equals(relative) ? gameDir : gameDir.resolve(relative);
        try {
            if (!relative.endsWith(".toml")) {
                Files.createDirectories(resolved);
            }
        } catch (Exception ignored) {
        }
        return resolved;
    }

    public static Path getOrCreateGameRelativePath(Path path) {
        Path resolved = Path.of(System.getProperty("puzzle.gameDir", ".")).resolve(path);
        try {
            Files.createDirectories(resolved);
        } catch (Exception ignored) {
        }
        return resolved;
    }

    public static void loadAbsolutePaths(Path path) {
        // Puzzle resolves paths lazily; nothing to precompute.
    }
}

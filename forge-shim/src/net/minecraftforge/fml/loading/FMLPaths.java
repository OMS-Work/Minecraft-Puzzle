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
package net.minecraftforge.fml.loading;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Standard game directories exposed by FML (backed by {@code -Dpuzzle.gameDir}). */
public enum FMLPaths {
    GAMEDIR(""),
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
        Path gameDir = gameDir();
        Path resolved = relative.isEmpty() ? gameDir : gameDir.resolve(relative);
        if (this != FMLCONFIG) {
            try {
                Files.createDirectories(resolved);
            } catch (IOException ignored) {
            }
        }
        return resolved;
    }

    public static Path getOrCreateGameRelativePath(Path path) {
        Path resolved = gameDir().resolve(path);
        try {
            Files.createDirectories(resolved);
        } catch (IOException ignored) {
        }
        return resolved;
    }

    private static Path gameDir() {
        String configured = System.getProperty("puzzle.gameDir");
        if (configured == null || configured.isBlank()) {
            configured = ".";
        }
        return Path.of(configured).toAbsolutePath().normalize();
    }
}

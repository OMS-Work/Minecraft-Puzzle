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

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
package dev.puzzle.compat;

import java.nio.file.Path;

/** NeoForge answers for GlitchCore's environment stubs. */
public final class GlitchCoreBridge {

    private GlitchCoreBridge() {
    }

    public static boolean isClient() {
        return "client".equals(System.getProperty("puzzle.side"));
    }

    public static Path configPath() {
        return Path.of(System.getProperty("puzzle.gameDir", ".")).toAbsolutePath().resolve("config");
    }

    public static boolean isModLoaded(String modId) {
        try {
            Class<?> modList = Class.forName("net.neoforged.fml.ModList", true,
                    GlitchCoreBridge.class.getClassLoader());
            Object instance = modList.getMethod("get").invoke(null);
            return Boolean.TRUE.equals(modList.getMethod("isLoaded", String.class)
                    .invoke(instance, modId));
        } catch (Throwable failure) {
            return false;
        }
    }
}

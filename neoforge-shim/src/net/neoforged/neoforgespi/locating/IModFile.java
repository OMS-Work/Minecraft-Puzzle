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
        // Never null: NeoForge's contract returns a resolvable (if absent) path and callers wrap it with Optional.of, so a null would turn into an NPE inside mod code.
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

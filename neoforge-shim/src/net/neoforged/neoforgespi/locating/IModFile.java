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

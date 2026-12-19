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
import java.util.List;
import java.util.Map;

/** A mod as Puzzle sees it: one format-independent record produced by an adapter. {@code jar} points at the jar that should be put on the class path (already remapped if needed). */
public record ModDescriptor(String id,
                            String version,
                            String name,
                            Platform platform,
                            Path jar,
                            Map<String, List<String>> entrypoints,
                            Map<String, String> depends,
                            List<String> mixins,
                            List<String> warnings,
                            String description) {

    public List<String> entrypoints(String kind) {
        return entrypoints.getOrDefault(kind, List.of());
    }
}

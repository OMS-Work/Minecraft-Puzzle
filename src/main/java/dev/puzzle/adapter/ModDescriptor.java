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
                            String description,
                            Map<String, String> entrypointAdapters) {

    public ModDescriptor(String id, String version, String name, Platform platform, Path jar,
                         Map<String, List<String>> entrypoints, Map<String, String> depends,
                         List<String> mixins, List<String> warnings, String description) {
        this(id, version, name, platform, jar, entrypoints, depends, mixins, warnings, description, Map.of());
    }

    public List<String> entrypoints(String kind) {
        return entrypoints.getOrDefault(kind, List.of());
    }

    public String entrypointAdapter(String kind, String value) {
        return entrypointAdapters.get(kind + "\u0000" + value);
    }
}

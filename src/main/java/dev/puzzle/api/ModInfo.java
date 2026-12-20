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
package dev.puzzle.api;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public record ModInfo(String id, String version, String name, String platform, Path path,
                      Map<String, List<String>> entrypoints, Map<String, String> depends, Map<String, String> entrypointAdapters) {

    public ModInfo(String id, String version, String name, String platform, Path path,
                   Map<String, List<String>> entrypoints, Map<String, String> depends) {
        this(id, version, name, platform, path, entrypoints, depends, Map.of());
    }

    public List<String> entrypoints(String kind) {
        return entrypoints.getOrDefault(kind, List.of());
    }

    public String entrypointAdapter(String kind, String value) {
        return entrypointAdapters.get(kind + "\u0000" + value);
    }
}

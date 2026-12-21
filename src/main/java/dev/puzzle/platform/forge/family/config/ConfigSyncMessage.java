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
package dev.puzzle.platform.forge.family.config;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** 专用服务端 → 客户端的配置档同步消息（家族内核中性契约）。 */
public record ConfigSyncMessage(String modId, String type, String fileName,
                                Map<String, String> snapshot) {

    public ConfigSyncMessage {
        Objects.requireNonNull(modId, "modId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(fileName, "fileName");
        snapshot = snapshot == null ? Map.of() : Map.copyOf(snapshot);
    }

    /** Build an empty mutable snapshot for message construction. */
    public static Map<String, String> newSnapshot() {
        return new LinkedHashMap<>();
    }
}

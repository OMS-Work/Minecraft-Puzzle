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
package net.neoforged.neoforgespi.language;

import java.util.List;

/** Minimal mod-file info. */
public interface IModFileInfo {

    default String moduleName() {
        return "puzzle";
    }

    default List<?> getMods() {
        return List.of();
    }

    default String getModFile() {
        return "";
    }

    default String versionString() {
        return "0.0.0";
    }

    default net.neoforged.neoforgespi.locating.IModFile getFile() {
        return net.neoforged.neoforgespi.locating.IModFile.EMPTY;
    }

    default IConfigurable getConfig() {
        return new IConfigurable() {
        };
    }

    default String getLicense() {
        return "";
    }

    default java.util.Map<String, Object> getFileProperties() {
        return java.util.Map.of();
    }
}

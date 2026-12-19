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

import org.apache.maven.artifact.versioning.ArtifactVersion;

/** Minimal NeoForge mod metadata view. */
public interface IModInfo {

    ArtifactVersion getVersion();

    default String getModId() {
        return "";
    }

    default String getDisplayName() {
        return getModId();
    }

    default IModFileInfo getOwningFile() {
        return new IModFileInfo() {
            @Override
            public String getModFile() {
                return getModId();
            }
        };
    }

    default java.util.Map<String, Object> getModProperties() {
        return java.util.Map.of();
    }

    default IConfigurable getConfig() {
        return new IConfigurable() {
        };
    }

    default String getDescription() {
        return "";
    }

    default java.util.Optional<String> getLogoFile() {
        return java.util.Optional.empty();
    }

    default java.util.Optional<String> getModURL() {
        return java.util.Optional.empty();
    }

    default java.util.List<?> getDependencies() {
        return java.util.List.of();
    }
}

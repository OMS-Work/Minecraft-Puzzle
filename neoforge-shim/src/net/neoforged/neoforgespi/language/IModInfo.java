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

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

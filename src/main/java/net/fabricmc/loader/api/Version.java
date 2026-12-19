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
package net.fabricmc.loader.api;

/** Minimal Fabric Version: wraps a friendly version string. */
public interface Version extends Comparable<Version> {

    String getFriendlyString();

    @Override
    default int compareTo(Version other) {
        return getFriendlyString().compareTo(other.getFriendlyString());
    }

    static Version parse(String version) {
        String value = version == null || version.isBlank() ? "0.0.0" : version;
        try {
            return SemanticVersion.parse(value);
        } catch (VersionParsingException ignored) {
            return () -> value;
        }
    }
}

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
package org.apache.maven.artifact.versioning;

/** Text-backed implementation good enough for version comparisons and display. */
public class DefaultArtifactVersion implements ArtifactVersion {

    private String version;

    public DefaultArtifactVersion() {
        this("0.0.0");
    }

    public DefaultArtifactVersion(String version) {
        parseVersion(version);
    }

    @Override
    public void parseVersion(String version) {
        this.version = version == null || version.isBlank() ? "0.0.0" : version;
    }

    @Override
    public int compareTo(ArtifactVersion other) {
        return toString().compareTo(String.valueOf(other));
    }

    @Override
    public int getMajorVersion() {
        return component(0);
    }

    @Override
    public int getMinorVersion() {
        return component(1);
    }

    @Override
    public int getIncrementalVersion() {
        return component(2);
    }

    @Override
    public int getBuildNumber() {
        return 0;
    }

    @Override
    public String getQualifier() {
        return null;
    }

    private int component(int index) {
        String[] parts = version.split("[^0-9]+");
        int seen = 0;
        for (String part : parts) {
            if (part.isEmpty()) {
                continue;
            }
            if (seen++ == index) {
                try {
                    return Integer.parseInt(part);
                } catch (NumberFormatException ignored) {
                    return 0;
                }
            }
        }
        return 0;
    }

    @Override
    public String toString() {
        return version;
    }
}

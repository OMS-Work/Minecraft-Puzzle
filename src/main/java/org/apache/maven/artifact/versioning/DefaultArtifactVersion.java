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

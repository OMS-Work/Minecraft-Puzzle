/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

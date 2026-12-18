/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package org.apache.maven.artifact.versioning;

/** Minimal Maven ArtifactVersion interface used by mod mixin plugins at runtime. */
public interface ArtifactVersion extends Comparable<ArtifactVersion> {
    int getMajorVersion();
    int getMinorVersion();
    int getIncrementalVersion();
    int getBuildNumber();
    String getQualifier();
    void parseVersion(String version);
    String getVersion();
    boolean equals(Object other);
    int hashCode();
    String toString();
}
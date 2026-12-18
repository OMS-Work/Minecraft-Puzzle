/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package org.apache.maven.artifact.versioning;

/** One lower/upper bound pair of a Maven version range. */
public class Restriction {
    private final ArtifactVersion lowerBound;
    private final boolean lowerBoundInclusive;
    private final ArtifactVersion upperBound;
    private final boolean upperBoundInclusive;

    public Restriction(ArtifactVersion lowerBound, boolean lowerBoundInclusive,
                       ArtifactVersion upperBound, boolean upperBoundInclusive) {
        this.lowerBound = lowerBound;
        this.lowerBoundInclusive = lowerBoundInclusive;
        this.upperBound = upperBound;
        this.upperBoundInclusive = upperBoundInclusive;
    }

    public ArtifactVersion getLowerBound() {
        return lowerBound;
    }

    public boolean isLowerBoundInclusive() {
        return lowerBoundInclusive;
    }

    public ArtifactVersion getUpperBound() {
        return upperBound;
    }

    public boolean isUpperBoundInclusive() {
        return upperBoundInclusive;
    }

    public boolean containsVersion(ArtifactVersion version) {
        if (lowerBound != null) {
            int cmp = lowerBound.compareTo(version);
            if (cmp > 0 || (cmp == 0 && !lowerBoundInclusive)) {
                return false;
            }
        }
        if (upperBound != null) {
            int cmp = upperBound.compareTo(version);
            if (cmp < 0 || (cmp == 0 && !upperBoundInclusive)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        return (lowerBoundInclusive ? "[" : "(")
                + (lowerBound == null ? "" : lowerBound)
                + ","
                + (upperBound == null ? "" : upperBound)
                + (upperBoundInclusive ? "]" : ")");
    }
}
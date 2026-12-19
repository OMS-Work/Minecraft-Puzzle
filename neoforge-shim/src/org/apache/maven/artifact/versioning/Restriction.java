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

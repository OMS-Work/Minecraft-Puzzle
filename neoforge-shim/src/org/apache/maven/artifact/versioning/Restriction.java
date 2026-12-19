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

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

import java.util.ArrayList;
import java.util.List;

/** Minimal Maven version range implementation used by mod mixin plugins. */
public class VersionRange {
    private final ArtifactVersion recommendedVersion;
    private final List<Restriction> restrictions;

    public VersionRange() {
        this(null, new ArrayList<>());
    }

    public VersionRange(ArtifactVersion recommendedVersion) {
        this(recommendedVersion, new ArrayList<>());
    }

    public VersionRange(ArtifactVersion recommendedVersion, List<Restriction> restrictions) {
        this.recommendedVersion = recommendedVersion;
        this.restrictions = restrictions == null ? new ArrayList<>() : new ArrayList<>(restrictions);
    }

    public ArtifactVersion getRecommendedVersion() {
        return recommendedVersion;
    }

    public List<Restriction> getRestrictions() {
        return new ArrayList<>(restrictions);
    }

    public boolean isSelectedVersionKnown(ArtifactVersion selected) {
        return restrictions.stream().anyMatch(restriction -> restriction.containsVersion(selected));
    }

    public boolean containsVersion(ArtifactVersion version) {
        if (version == null) {
            return false;
        }
        if (restrictions.isEmpty()) {
            return recommendedVersion != null && recommendedVersion.compareTo(version) == 0;
        }
        return restrictions.stream().anyMatch(restriction -> restriction.containsVersion(version));
    }

    public static boolean matchVersion(List<Restriction> restrictions, ArtifactVersion version) {
        return restrictions == null || restrictions.stream().anyMatch(r -> r.containsVersion(version));
    }

    public static VersionRange createFromVersionSpec(String spec)
            throws InvalidVersionSpecificationException {
        if (spec == null || spec.isBlank()) {
            throw new InvalidVersionSpecificationException("Version spec is empty");
        }
        String trimmed = spec.trim();
        List<Restriction> restrictions = new ArrayList<>();
        ArtifactVersion recommended = null;
        int index = 0;
        while (index < trimmed.length()) {
            char first = trimmed.charAt(index);
            if (first == '[' || first == '(') {
                int end = index + 1;
                while (end < trimmed.length() && trimmed.charAt(end) != ']' && trimmed.charAt(end) != ')') {
                    end++;
                }
                if (end >= trimmed.length()) {
                    throw new InvalidVersionSpecificationException("Unbounded range: " + spec);
                }
                boolean upperInclusive = trimmed.charAt(end) == ']';
                String body = trimmed.substring(index + 1, end);
                int comma = body.indexOf(',');
                if (comma < 0) {
                    if (body.isBlank()) {
                        throw new InvalidVersionSpecificationException("Empty range: " + spec);
                    }
                    ArtifactVersion exact = new DefaultArtifactVersion(body.trim());
                    restrictions.add(new Restriction(exact, true, exact, true));
                } else {
                    String lower = body.substring(0, comma).trim();
                    String upper = body.substring(comma + 1).trim();
                    ArtifactVersion lowerVersion = lower.isEmpty() ? null : new DefaultArtifactVersion(lower);
                    ArtifactVersion upperVersion = upper.isEmpty() ? null : new DefaultArtifactVersion(upper);
                    restrictions.add(new Restriction(lowerVersion, first == '[', upperVersion, upperInclusive));
                }
                index = end + 1;
            } else {
                int end = index;
                while (end < trimmed.length() && trimmed.charAt(end) != ',') {
                    end++;
                }
                String soft = trimmed.substring(index, end).trim();
                if (!soft.isEmpty()) {
                    ArtifactVersion version = new DefaultArtifactVersion(soft);
                    if (recommended == null) {
                        recommended = version;
                    }
                    restrictions.add(new Restriction(version, true, version, true));
                }
                index = end + 1;
            }
            while (index < trimmed.length() && trimmed.charAt(index) == ',') {
                index++;
            }
        }
        if (recommended == null && restrictions.size() == 1 && restrictions.get(0).getLowerBound() != null
                && restrictions.get(0).getLowerBound().equals(restrictions.get(0).getUpperBound())) {
            recommended = restrictions.get(0).getLowerBound();
        }
        return new VersionRange(recommended, restrictions);
    }

    public VersionRange cloneOf() {
        return new VersionRange(recommendedVersion, restrictions);
    }

    @Override
    public String toString() {
        if (!restrictions.isEmpty()) {
            StringBuilder builder = new StringBuilder();
            for (Restriction restriction : restrictions) {
                if (builder.length() > 0) {
                    builder.append(',');
                }
                builder.append(restriction);
            }
            return builder.toString();
        }
        return recommendedVersion == null ? "ANY" : recommendedVersion.toString();
    }
}

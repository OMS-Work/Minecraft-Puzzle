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
package net.fabricmc.loader.api;

/** Minimal semantic-version view over a friendly version string. */
public interface SemanticVersion extends Version {

    int COMPONENT_WILDCARD = Integer.MIN_VALUE;

    int getVersionComponentCount();

    int getVersionComponent(int position);

    java.util.Optional<String> getPrereleaseKey();

    java.util.Optional<String> getBuildKey();

    boolean hasWildcard();

    @Override
    default int compareTo(Version other) {
        if (other instanceof SemanticVersion semantic) {
            return compareTo(semantic);
        }
        return Version.super.compareTo(other);
    }

    default int compareTo(SemanticVersion other) {
        String[] left = getFriendlyString().split("[.-]");
        String[] right = other.getFriendlyString().split("[.-]");
        int length = Math.max(left.length, right.length);
        for (int i = 0; i < length; i++) {
            String a = i < left.length ? left[i] : "0";
            String b = i < right.length ? right[i] : "0";
            int result;
            try {
                result = Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
            } catch (NumberFormatException ignored) {
                result = a.compareTo(b);
            }
            if (result != 0) {
                return result;
            }
        }
        return 0;
    }

    static SemanticVersion parse(String version) throws VersionParsingException {
        if (version == null || version.isBlank()) {
            throw new VersionParsingException("empty version");
        }
        final String value = version.trim();
        return new SemanticVersion() {
            @Override
            public String getFriendlyString() {
                return value;
            }

            @Override
            public int getVersionComponentCount() {
                return value.split("[.-]").length;
            }

            @Override
            public int getVersionComponent(int position) {
                String[] parts = value.split("[.-]");
                if (position < 0 || position >= parts.length) {
                    return 0;
                }
                try {
                    return Integer.parseInt(parts[position]);
                } catch (NumberFormatException ignored) {
                    return 0;
                }
            }

            @Override
            public java.util.Optional<String> getPrereleaseKey() {
                int dash = value.indexOf('-');
                if (dash < 0) {
                    return java.util.Optional.empty();
                }
                String rest = value.substring(dash + 1);
                int plus = rest.indexOf('+');
                return java.util.Optional.of(plus >= 0 ? rest.substring(0, plus) : rest);
            }

            @Override
            public java.util.Optional<String> getBuildKey() {
                int plus = value.indexOf('+');
                return plus < 0 ? java.util.Optional.empty() : java.util.Optional.of(value.substring(plus + 1));
            }

            @Override
            public boolean hasWildcard() {
                return value.contains("x") || value.contains("X") || value.contains("*");
            }
        };
    }
}

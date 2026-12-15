/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.api;

/** Minimal semantic-version view over a friendly version string. */
public interface SemanticVersion extends Version {

    int getVersionComponentCount();

    int getVersionComponent(int position);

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
        };
    }
}

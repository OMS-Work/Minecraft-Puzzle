/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.api;

/** Minimal Fabric Version: wraps a friendly version string. */
public interface Version extends Comparable<Version> {

    String getFriendlyString();

    @Override
    default int compareTo(Version other) {
        return getFriendlyString().compareTo(other.getFriendlyString());
    }

    static Version parse(String version) {
        String value = version == null || version.isBlank() ? "0.0.0" : version;
        try {
            return SemanticVersion.parse(value);
        } catch (VersionParsingException ignored) {
            return () -> value;
        }
    }
}

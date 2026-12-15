/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforgespi.language;

import org.apache.maven.artifact.versioning.ArtifactVersion;

/** Minimal NeoForge mod metadata view. */
public interface IModInfo {

    ArtifactVersion getVersion();

    default String getModId() {
        return "";
    }

    default String getDisplayName() {
        return getModId();
    }

    default IModFileInfo getOwningFile() {
        return new IModFileInfo() {
            @Override
            public String getModFile() {
                return getModId();
            }
        };
    }

    default java.util.Map<String, Object> getModProperties() {
        return java.util.Map.of();
    }

    default IConfigurable getConfig() {
        return new IConfigurable() {
        };
    }

    default String getDescription() {
        return "";
    }

    default java.util.Optional<String> getLogoFile() {
        return java.util.Optional.empty();
    }

    default java.util.Optional<String> getModURL() {
        return java.util.Optional.empty();
    }

    default java.util.List<?> getDependencies() {
        return java.util.List.of();
    }
}

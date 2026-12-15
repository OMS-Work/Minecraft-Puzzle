/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.neoforged.neoforgespi.language;

import java.util.List;

/** Minimal mod-file info. */
public interface IModFileInfo {

    default String moduleName() {
        return "puzzle";
    }

    default List<?> getMods() {
        return List.of();
    }

    default String getModFile() {
        return "";
    }

    default String versionString() {
        return "0.0.0";
    }

    default net.neoforged.neoforgespi.locating.IModFile getFile() {
        return net.neoforged.neoforgespi.locating.IModFile.EMPTY;
    }

    default IConfigurable getConfig() {
        return new IConfigurable() {
        };
    }

    default String getLicense() {
        return "";
    }

    default java.util.Map<String, Object> getFileProperties() {
        return java.util.Map.of();
    }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.api.metadata;

import net.fabricmc.loader.api.ModContainer;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;

public interface ModOrigin {

    Kind getKind();

    List<Path> getPaths();

    default Collection<ModContainer> getParentMods() {
        return List.of();
    }

    enum Kind {
        PATH,
        NESTED,
        UNKNOWN
    }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.api.metadata;

import net.fabricmc.loader.api.Version;

import java.util.Collection;
import java.util.List;

public interface ModDependency {

    Kind getKind();

    String getModId();

    default Collection<Version> getVersionRequirements() {
        return List.of();
    }

    boolean matches(Version version);

    enum Kind {
        DEPENDS,
        RECOMMENDS,
        SUGGESTS,
        CONFLICTS,
        BREAKS
    }
}

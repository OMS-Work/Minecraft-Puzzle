/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package net.fabricmc.loader.api;

import net.fabricmc.loader.api.metadata.ModMetadata;
import net.fabricmc.loader.api.metadata.ModOrigin;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ModContainer {

    ModMetadata getMetadata();

    default List<Path> getRootPaths() {
        return List.of();
    }

    default Optional<Path> findPath(String path) {
        return Optional.empty();
    }

    default ModOrigin getOrigin() {
        return new ModOrigin() {
            @Override
            public ModOrigin.Kind getKind() {
                return ModOrigin.Kind.UNKNOWN;
            }

            @Override
            public List<Path> getPaths() {
                return getRootPaths();
            }
        };
    }

    default Optional<ModContainer> getContainingMod() {
        return Optional.empty();
    }

    default Collection<ModContainer> getContainedMods() {
        return List.of();
    }

    default Path getRoot() {
        List<Path> roots = getRootPaths();
        return roots.isEmpty() ? Path.of(".") : roots.get(0);
    }

    default Path getRootPath() {
        return getRoot();
    }

    default Path getPath(String path) {
        return getRootPath().resolve(path);
    }
}

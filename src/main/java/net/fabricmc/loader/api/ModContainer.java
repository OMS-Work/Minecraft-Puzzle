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

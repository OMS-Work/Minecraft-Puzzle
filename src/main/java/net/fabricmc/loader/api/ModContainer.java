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

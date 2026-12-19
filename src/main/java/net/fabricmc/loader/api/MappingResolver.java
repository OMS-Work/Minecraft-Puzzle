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

/** Mapping resolver: Puzzle runs on Mojmap, so names usually need no remapping. */
public interface MappingResolver {

    String getCurrentNamespace();

    default String mapClassName(String namespace, String className) {
        return className;
    }

    default String mapMethodName(String namespace, String owner, String name, String descriptor) {
        return name;
    }

    default String mapFieldName(String namespace, String owner, String name, String descriptor) {
        return name;
    }
}

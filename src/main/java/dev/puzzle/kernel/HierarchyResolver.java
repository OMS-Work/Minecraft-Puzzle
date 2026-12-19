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
package dev.puzzle.kernel;

/**
 * Loader-aware type hierarchy lookup for bytecode writers that need a common super class
 * ({@code ClassWriter.getCommonSuperClass}). Implementations must never trigger recursive class
 * loading on a transform thread — answer from the indexed classpath or fall back to
 * {@code java/lang/Object}, which is always a valid (conservative) answer for frame computation.
 */
@FunctionalInterface
public interface HierarchyResolver {

    /** Internal names ({@code net/minecraft/world/entity/Entity}); never null. */
    String commonSuperClass(String internalNameA, String internalNameB);

    /** Conservative resolver: everything meets at {@code java/lang/Object}. */
    HierarchyResolver OBJECT_ONLY = (a, b) -> "java/lang/Object";
}

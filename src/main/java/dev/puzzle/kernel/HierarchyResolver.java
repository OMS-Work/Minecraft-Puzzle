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

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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
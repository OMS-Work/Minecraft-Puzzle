/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel;

/** One step in the class-loading transform pipeline. */
public interface ClassTransformer {

    /** Cheap, must-not-throw predicate: does this transformer touch the given class? */
    boolean appliesTo(String name);

    /** Rewrites the class bytes. Only called when {@link #appliesTo} returned true. */
    byte[] transform(String name, byte[] bytes);
}

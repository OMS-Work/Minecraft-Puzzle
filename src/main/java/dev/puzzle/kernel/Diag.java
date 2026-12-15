/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel;

/**
 * Central diagnostic switch. Verbose output is opt-in per category via a system property:
 * {@code -Dpuzzle.debug.&lt;category&gt;=true}. Default behaviour prints only the essential
 * one-line summaries, never per-class or per-config noise.
 */
public final class Diag {

    private Diag() {
    }

    /** True when {@code -Dpuzzle.debug.<category>=true} is set. */
    public static boolean enabled(String category) {
        return Boolean.getBoolean("puzzle.debug." + category);
    }
}

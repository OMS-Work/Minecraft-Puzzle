/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel;

/** Logical side a class is being loaded for. */
public enum TransformSide {
    CLIENT,
    DEDICATED_SERVER;

    /** Reads {@code puzzle.side} (set by {@code Bootstrap}); anything but "client" is server. */
    public static TransformSide fromProperty(String side) {
        return "client".equalsIgnoreCase(side) ? CLIENT : DEDICATED_SERVER;
    }

    public static TransformSide current() {
        return fromProperty(System.getProperty("puzzle.side"));
    }
}
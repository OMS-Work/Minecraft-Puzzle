/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.mixin;

/** Single source of truth for whether mod mixins are applied (default: on). */
public final class MixinSettings {

    private MixinSettings() {
    }

    public static boolean enabled() {
        return !"false".equalsIgnoreCase(System.getProperty("puzzle.mixins.apply", "true"));
    }
}

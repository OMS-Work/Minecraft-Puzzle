/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.mixin;

import org.spongepowered.asm.service.IPropertyKey;

public final class PuzzlePropertyKey implements IPropertyKey {

    final String name;

    PuzzlePropertyKey(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}

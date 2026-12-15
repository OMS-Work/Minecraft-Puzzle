/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.mixindemo;

import dev.puzzle.api.ModInitializer;
import dev.puzzle.api.Puzzle;

public final class MixinDemoMod implements ModInitializer {
    @Override
    public void onInitialize() {
        Puzzle.getLoader().log("mixin demo mod initialised");
    }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.mixin;

import org.spongepowered.asm.service.IMixinServiceBootstrap;

/** Tells Mixin which service class to instantiate (selected via the mixin.service system property). */
public final class PuzzleMixinBootstrap implements IMixinServiceBootstrap {

    @Override
    public String getName() {
        return "Puzzle";
    }

    @Override
    public String getServiceClassName() {
        return PuzzleMixinService.class.getName();
    }

    @Override
    public void bootstrap() {
    }
}

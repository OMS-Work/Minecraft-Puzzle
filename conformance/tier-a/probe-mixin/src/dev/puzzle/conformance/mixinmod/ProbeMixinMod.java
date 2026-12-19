/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.conformance.mixinmod;

import dev.puzzle.api.ModInitializer;

/**
 * Tier A probe entrypoint.
 *
 * <p>Kept in a sibling package of {@code dev.puzzle.conformance.mixin} because Mixin reserves the
 * mixin-config package (and its sub-packages) for mixin classes; an entrypoint referenced directly
 * from that package triggers an {@code IllegalClassLoadError}.</p>
 */
public final class ProbeMixinMod implements ModInitializer {

    @Override
    public void onInitialize() {
        System.out.println("[probe-mixin] initialised");
    }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel.transform;

import dev.puzzle.kernel.ClassTransformer;

/** Applies Fabric access-widener rules to every class that reaches the loader. */
public final class AccessWidenerTransformer implements ClassTransformer {

    @Override
    public dev.puzzle.kernel.TransformStage stage() {
        return dev.puzzle.kernel.TransformStage.ACCESS;
    }

    @Override
    public String owner() {
        return "kernel:access-widener";
    }

    @Override
    public boolean appliesTo(String name) {
        return true;
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        return dev.puzzle.aw.AccessWidener.apply(name, bytes);
    }
}

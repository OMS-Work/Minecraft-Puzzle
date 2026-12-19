/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import dev.puzzle.kernel.ClassTransformer;

/** Installs the SavedData null guard after Mixin has applied, so Fabric's {@code PersistentStateManagerMixin} still sees the original {@code DataFixTypes.update} call it wraps. */
public final class DimensionDataStoragePostStage implements ClassTransformer {

    @Override
    public dev.puzzle.kernel.TransformStage stage() {
        return dev.puzzle.kernel.TransformStage.POST;
    }

    @Override
    public String owner() {
        return "compat:dimension-data-storage-post";
    }

    @Override
    public boolean appliesTo(String name) {
        return DimensionDataStorageCompat.appliesTo(name);
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        return DimensionDataStorageCompat.patch(name, bytes);
    }
}
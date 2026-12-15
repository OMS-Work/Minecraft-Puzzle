/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel.transform;

import dev.puzzle.kernel.ClassTransformer;

import java.util.function.BiFunction;
import java.util.function.Predicate;

/**
 * A single named bytecode patch exposed as a {@link ClassTransformer}. The predicate is the patch's
 * own name guard (see {@code XxxCompat.appliesTo}); the transform is the patch body. Keeping them as
 * one object lets every compat patch become an ordinary, independently ordered step in the pipeline
 * instead of a hard-coded line in {@code CompatPatches}.
 */
public final class PatchTransformer implements ClassTransformer {

    private final String name;
    private final Predicate<String> appliesTo;
    private final BiFunction<String, byte[], byte[]> transform;

    public PatchTransformer(String name, Predicate<String> appliesTo,
                            BiFunction<String, byte[], byte[]> transform) {
        this.name = name;
        this.appliesTo = appliesTo;
        this.transform = transform;
    }

    @Override
    public boolean appliesTo(String name) {
        return appliesTo.test(name);
    }

    @Override
    public byte[] transform(String name, byte[] bytes) {
        return transform.apply(name, bytes);
    }

    @Override
    public String toString() {
        return "PatchTransformer[" + name + "]";
    }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel;

import java.util.List;

/** An ordered, immutable list of {@link ClassTransformer}s applied left-to-right. */
public final class TransformPipeline {

    private final List<ClassTransformer> transformers;

    public TransformPipeline(List<ClassTransformer> transformers) {
        this.transformers = List.copyOf(transformers);
    }

    public static TransformPipeline of(ClassTransformer... transformers) {
        return new TransformPipeline(List.of(transformers));
    }

    public byte[] apply(String name, byte[] bytes) {
        byte[] current = bytes;
        for (ClassTransformer transformer : transformers) {
            if (transformer.appliesTo(name)) {
                current = transformer.transform(name, current);
            }
        }
        return current;
    }
}

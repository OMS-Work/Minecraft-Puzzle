/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel.transform;

import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.TransformStage;

import java.util.function.BiFunction;
import java.util.function.Predicate;

/**
 * A single named bytecode patch exposed as a {@link ClassTransformer}. The predicate is the patch's
 * own name guard (see {@code XxxCompat.appliesTo}); the transform is the patch body. Keeping them as
 * one object lets every compat patch become an ordinary, independently ordered step in the pipeline
 * instead of a hard-coded line in {@code CompatPatches}.
 *
 * <p>Compat patches live in {@link TransformStage#PATCH} by default and are attributed as
 * {@code compat:<name>} unless an explicit owner is supplied.</p>
 */
public final class PatchTransformer implements ClassTransformer {

    private final String name;
    private final TransformStage stage;
    private final int priority;
    private final String owner;
    private final Predicate<String> appliesTo;
    private final BiFunction<String, byte[], byte[]> transform;

    public PatchTransformer(String name, Predicate<String> appliesTo,
                            BiFunction<String, byte[], byte[]> transform) {
        this(name, TransformStage.PATCH, 0, "compat:" + name, appliesTo, transform);
    }

    public PatchTransformer(String name, TransformStage stage, int priority, String owner,
                            Predicate<String> appliesTo,
                            BiFunction<String, byte[], byte[]> transform) {
        this.name = name;
        this.stage = stage == null ? TransformStage.PATCH : stage;
        this.priority = priority;
        this.owner = owner == null || owner.isEmpty() ? "compat:" + name : owner;
        this.appliesTo = appliesTo;
        this.transform = transform;
    }

    @Override
    public TransformStage stage() {
        return stage;
    }

    @Override
    public int priority() {
        return priority;
    }

    @Override
    public String owner() {
        return owner;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public boolean appliesTo(String clsName) {
        return appliesTo.test(clsName);
    }

    @Override
    public byte[] transform(String clsName, byte[] bytes) {
        return transform.apply(clsName, bytes);
    }

    @Override
    public String toString() {
        return "PatchTransformer[" + name + "]";
    }
}
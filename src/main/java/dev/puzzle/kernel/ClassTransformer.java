/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel;

/**
 * One step in the class-loading transform pipeline. Transformers are ordered by
 * {@link #stage()} then {@link #priority()} (then registration order) and applied to ids that
 * reach {@code GameClassLoader.findClass} for which {@link #appliesTo(String)} is true.
 *
 * <p>This is the kernel primitive of the forge-block refactor: every platform or mod may declare
 * bytecode edits, but only here — attributable ({@link #owner()}), ordered ({@link #stage()} /
 * {@link #priority()}) and dumpable.</p>
 *
 * <p>Implementations must be thread-safe: class loading transforms classes concurrently.</p>
 */
public interface ClassTransformer {

    /** Pipeline stage. Defaults to {@link TransformStage#PATCH} for legacy patch transformers. */
    default TransformStage stage() {
        return TransformStage.PATCH;
    }

    /** Order inside the stage; lower runs first. Equal non-zero priorities from different owners are reported as conflicts. */
    default int priority() {
        return 0;
    }

    /** Attribution tag: {@code kernel}, {@code compat:<name>}, {@code platform:forge}, {@code mod:<id>}... */
    default String owner() {
        return "kernel";
    }

    /** Short transformer name used in reports; defaults to the simple class name. */
    default String name() {
        return getClass().getSimpleName();
    }

    /** Cheap, must-not-throw predicate: does this transformer touch the given dotted class name? */
    boolean appliesTo(String name);

    /** Rewrites the class bytes. Only called when {@link #appliesTo} returned true. */
    byte[] transform(String name, byte[] bytes);

    /**
     * Context-aware entry point used by {@link TransformPipeline}. Legacy transformers only see the
     * class name; context-aware ones override this to read side/platform/loader/hierarchy.
     */
    default byte[] transform(TransformContext ctx, byte[] bytes) {
        return transform(ctx.className(), bytes);
    }
}
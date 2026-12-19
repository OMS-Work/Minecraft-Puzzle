/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel;

/**
 * Ordered stages of the class-loading transform pipeline (see docs/KERNEL_REWRITE.md and the
 * forge-block refactor plan §3.2):
 *
 * <pre>RAW → REMAP → PATCH → ACCESS → MIXIN → DIST → FRAMES → POST → DEFINE</pre>
 *
 * <p>Within one stage transformers are ordered by {@link ClassTransformer#priority()} and then by
 * registration order, so a stage is a coarse, reviewable contract while priority is the fine grain.
 * Stages that the current loader does not yet populate (REMAP / DIST / FRAMES) stay in the enum so
 * that adapter-declared transformers can target them without changing the pipeline.</p>
 */
public enum TransformStage {

    /** Obfuscated/intermediary → runtime namespace rewrites (kernel-mapping). */
    REMAP,
    /** Binary patches, synthetic-member injection, mod-driven bytecode fixes. */
    PATCH,
    /** Access widening: access transformers and access wideners. */
    ACCESS,
    /** Mixin (upstream SpongePowered Mixin + MixinExtras). */
    MIXIN,
    /** Dist cleaner: strip client-only classes/members on a dedicated server. */
    DIST,
    /** Stack-map frame (re)computation for classes whose writers skipped frames. */
    FRAMES,
    /** Post-generation structural fixups (interface grafts, mutable fields, default-method glue). */
    POST;

    /** Numeric sort key; declaration order is the contract. */
    public int order() {
        return ordinal();
    }
}
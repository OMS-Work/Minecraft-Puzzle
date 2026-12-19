/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.kernel.spi;

import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.TransformStage;

import java.util.List;

/**
 * Kernel-facing descriptor of a platform adapter (forge-block refactor plan §3.4). The adapter
 * itself lives outside the kernel (it may depend on platform types); the kernel only sees this SPI:
 * its id, its registry timing, the stage order it expects and any extra transformers it contributes.
 *
 * <p>Implementations should be stateless / thread-safe.</p>
 */
public interface PlatformAdapter {

    /** Stable id: {@code fabric}, {@code forge}, {@code neoforge}, {@code native}, ... */
    String id();

    default String displayName() {
        return id();
    }

    /** Registry timing contract of the platform. */
    default RegistryMode registryMode() {
        return RegistryMode.STAGED;
    }

    /**
     * Stage order the platform expects. The kernel pipeline filters empty stages out; adapters may
     * reorder DIST relative to MIXIN per platform and lock that order with a conformance test.
     */
    default List<TransformStage> pipelineStages() {
        return List.of(TransformStage.REMAP, TransformStage.PATCH, TransformStage.ACCESS,
                TransformStage.MIXIN, TransformStage.DIST, TransformStage.FRAMES, TransformStage.POST);
    }

    /**
     * Platform-default transformers contributed to the pipeline. Must only use kernel/ASM types
     * (invariant I1). Mod-declared rules are added by the kernel on top of these.
     */
    default List<ClassTransformer> defaultTransformers() {
        return List.of();
    }
}
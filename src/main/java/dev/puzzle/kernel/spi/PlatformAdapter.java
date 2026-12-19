/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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

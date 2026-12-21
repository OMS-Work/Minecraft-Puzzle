/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package dev.puzzle.kernel.spi;

import dev.puzzle.kernel.ClassTransformer;
import dev.puzzle.kernel.TransformStage;

import java.util.List;

/** Kernel-facing descriptor of a platform adapter (forge-block refactor plan §3.4). */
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

    /** Stage order the platform expects. */
    default List<TransformStage> pipelineStages() {
        return List.of(TransformStage.REMAP, TransformStage.PATCH, TransformStage.ACCESS,
                TransformStage.MIXIN, TransformStage.DIST, TransformStage.FRAMES, TransformStage.POST);
    }

    /** Platform-default transformers contributed to the pipeline. */
    default List<ClassTransformer> defaultTransformers() {
        return List.of();
    }
}

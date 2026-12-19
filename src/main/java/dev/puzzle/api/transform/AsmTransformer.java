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
package dev.puzzle.api.transform;

import dev.puzzle.kernel.TransformStage;

/**
 * Mod-provided ASM transformer. Register implementations through the standard service file
 * {@code META-INF/services/dev.puzzle.api.transform.AsmTransformer} inside a mod jar.
 */
public interface AsmTransformer {

    /** Pipeline stage; defaults to bytecode patch stage. */
    default TransformStage stage() {
        return TransformStage.PATCH;
    }

    /** Lower priorities run first within a stage. */
    default int priority() {
        return 100;
    }

    default String name() {
        return getClass().getSimpleName();
    }

    boolean appliesTo(String className);

    byte[] transform(String className, byte[] bytes);
}
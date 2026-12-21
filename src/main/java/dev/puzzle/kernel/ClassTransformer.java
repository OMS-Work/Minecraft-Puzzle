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
package dev.puzzle.kernel;

/** One step in the class-loading transform pipeline. */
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

    /** Context-aware entry point used by TransformPipeline. */
    default byte[] transform(TransformContext ctx, byte[] bytes) {
        return transform(ctx.className(), bytes);
    }
}

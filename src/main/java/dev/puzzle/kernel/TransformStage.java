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

/** Ordered stages of the class-loading transform pipeline (see docs/KERNEL_REWRITE.md and the forge-block refactor plan §3.2):. */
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

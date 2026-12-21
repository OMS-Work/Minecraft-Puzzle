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
package dev.puzzle.kernel.mixin;

/** Minimal Mixin engine SPI exposed to the kernel transform pipeline. */
public interface IMixinEngine {

    /** Engine identifier, either "upstream" (vendored sponge-mixin) or "self" (legacy Puzzle orchestration, experimental fallback). */
    String name();

    /** Engine / Mixin compatibility version, best-effort from the running environment. */
    String version();

    /** True when the engine's required classes are loadable and an active transformer is available. */
    boolean available();

    /** Master switch surfaced to the pipeline. */
    boolean isEnabled();

    /** Transforms the supplied target class bytes. */
    byte[] transformClassBytes(String name, byte[] bytes);

    /** Produces the generated/remapped mixin-duplicate class bytes for name, or null when this engine has no generated class for it. */
    byte[] generateClass(String name);
}

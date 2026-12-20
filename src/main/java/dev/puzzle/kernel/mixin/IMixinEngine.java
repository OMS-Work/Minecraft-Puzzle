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

/**
 * Minimal Mixin engine SPI exposed to the kernel transform pipeline.
 *
 * <p>The forge-block refactor P3 decision gate splits two possible engine implementations:
 * the vendored upstream Mixin ({@code org.spongepowered.asm.mixin}) and the legacy Puzzle
 * orchestration layer. This interface is the seam both adapters conform to; it deliberately
 * exposes only what the class-loading pipeline consumes — class byte transformation, generated
 * mixin class lookup, availability and the master enable switch.</p>
 *
 * <p>Implementations must be thread-safe: classes are transformed concurrently during loading.
 * Every method that returns bytes must degrade to the original input on any internal failure;
 * the pipeline never expects a {@link Throwable} to escape a transform call.</p>
 */
public interface IMixinEngine {

    /**
     * Engine identifier, either {@code "upstream"} (vendored sponge-mixin) or {@code "self"}
     * (legacy Puzzle orchestration, experimental fallback).
     */
    String name();

    /**
     * Engine / Mixin compatibility version, best-effort from the running environment.
     * Returns {@code "unknown"} when the environment cannot be queried.
     */
    String version();

    /**
     * True when the engine's required classes are loadable and an active transformer is
     * available. A false result means the pipeline must skip mixin processing for this engine
     * and fall back to the untransformed class bytes.
     */
    boolean available();

    /**
     * Master switch surfaced to the pipeline. Mirrors the {@code puzzle.mixins.apply} property;
     * an engine that reports disabled must not transform any class.
     */
    boolean isEnabled();

    /**
     * Transforms the supplied target class bytes.
     *
     * @param name  dotted binary class name of the mixin target
     * @param bytes raw class bytes read from the class source
     * @return transformed bytes, or the original {@code bytes} when no mixin applied or the
     *         transform failed
     */
    byte[] transformClassBytes(String name, byte[] bytes);

    /**
     * Produces the generated/remapped mixin-duplicate class bytes for {@code name}, or
     * {@code null} when this engine has no generated class for it. The pipeline treats a
     * {@code null} result as "no generated class" and continues with its other class sources.
     */
    byte[] generateClass(String name);
}

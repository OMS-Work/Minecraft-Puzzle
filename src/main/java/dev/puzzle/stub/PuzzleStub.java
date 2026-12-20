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
package dev.puzzle.stub;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a generated shape stub (class or method) produced by {@code tools/gen_shims.py}.
 *
 * <p>Retention is RUNTIME so {@link StubTracker} and diagnostics can enumerate the registered
 * stub set at runtime; the annotation records the source signature the stub was generated from
 * (official jar / classfile descriptor) so a silent no-op can be traced back to its origin.</p>
 *
 * <p>Hand-written semantic classes must <em>not</em> carry this annotation; it identifies the
 * "shape present, behavior not wired" boundary documented in LONGTAIL_PLAN §2.2.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD, ElementType.CONSTRUCTOR})
public @interface PuzzleStub {

    /** Source jar / artifact the signature was read from (e.g. {@code forge-52.1.21}). */
    String source();

    /** Owner internal name this stub class/member belongs to (slash-separated). */
    String owner();

    /** Member name; empty for a class-level stub or a constructor. */
    String member() default "";

    /** Descriptor (JVMC descriptor) of the stubbed member; empty for a class-level stub. */
    String desc() default "";

    /** Free-form note (generation skip reason, unsupported-signature note, ...). */
    String note() default "";
}

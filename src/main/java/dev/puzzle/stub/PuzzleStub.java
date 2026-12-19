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

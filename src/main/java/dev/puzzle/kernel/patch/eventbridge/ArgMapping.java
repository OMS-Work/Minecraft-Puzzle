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
package dev.puzzle.kernel.patch.eventbridge;

/**
 * One argument mapping for an event-bridge rule: where the argument pushed onto the
 * bridge call's operand stack comes from.
 *
 * <ul>
 *   <li>{@link #THIS} — the injected method's receiver ({@code this}), local slot 0.</li>
 *   <li>{@link #ARG} — an explicit method parameter by index (0-based).</li>
 *   <li>{@link #FIELD} — a field read on {@code this} ({@code GETFIELD}).</li>
 *   <li>{@link #CONST} — a fixed constant (null / String / primitive).</li>
 * </ul>
 *
 * <p>The kernel never names platform types here; all owner/field descriptors are carried as
 * plain strings, matching the declarative {@link EventBridgeRule} model.</p>
 */
public final class ArgMapping {

    public enum Source {
        THIS, ARG, FIELD, CONST
    }

    private final Source source;
    private final int index;
    private final String fieldName;
    private final String fieldDesc;
    private final Object constant;

    private ArgMapping(Source source, int index, String fieldName, String fieldDesc, Object constant) {
        this.source = source;
        this.index = index;
        this.fieldName = fieldName;
        this.fieldDesc = fieldDesc;
        this.constant = constant;
    }

    /** The receiver reference. */
    public static ArgMapping thisRef() {
        return new ArgMapping(Source.THIS, 0, null, null, null);
    }

    /** Parameter {@code index} (0-based) of the injected method. */
    public static ArgMapping arg(int index) {
        return new ArgMapping(Source.ARG, index, null, null, null);
    }

    /** {@code this.fieldName} with the given field descriptor (JVMC). */
    public static ArgMapping field(String fieldName, String fieldDesc) {
        return new ArgMapping(Source.FIELD, 0, fieldName, fieldDesc, null);
    }

    /** A fixed constant pushed at the call site. */
    public static ArgMapping constant(Object constant) {
        return new ArgMapping(Source.CONST, 0, null, null, constant);
    }

    public Source source() {
        return source;
    }

    public int index() {
        return index;
    }

    public String fieldName() {
        return fieldName;
    }

    public String fieldDesc() {
        return fieldDesc;
    }

    public Object constant() {
        return constant;
    }
}

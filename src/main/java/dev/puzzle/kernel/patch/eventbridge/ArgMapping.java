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

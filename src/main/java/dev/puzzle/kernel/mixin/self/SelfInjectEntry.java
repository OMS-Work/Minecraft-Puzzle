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
package dev.puzzle.kernel.mixin.self;

/**
 * One {@code @Inject} hook recorded for the native injector.
 *
 * @param targetMethodName   target method name (e.g. {@code "compute"})
 * @param targetMethodDesc  target method descriptor, or {@code null} to match by name only
 * @param at                 injection point: {@code HEAD} / {@code RETURN} / {@code TAIL} /
 *                           {@code INVOKE}
 * @param invokeTargetOwner matched invocation owner (internal name) for {@code INVOKE}, else null
 * @param invokeTargetName   matched invocation method name for {@code INVOKE}, else null
 * @param invokeTargetDesc   matched invocation descriptor for {@code INVOKE}, else null
 * @param callbackOwner      callback static method owner (internal name)
 * @param callbackName       callback static method name
 * @param callbackDesc      callback static method descriptor
 */
public record SelfInjectEntry(
        String targetMethodName,
        String targetMethodDesc,
        String at,
        String invokeTargetOwner,
        String invokeTargetName,
        String invokeTargetDesc,
        String callbackOwner,
        String callbackName,
        String callbackDesc) {

    /** Injection point: method head. */
    public static final String AT_HEAD = "HEAD";
    /** Injection point: before every return. */
    public static final String AT_RETURN = "RETURN";
    /** Injection point: before the last return (method tail). */
    public static final String AT_TAIL = "TAIL";
    /** Injection point: before a matched method invocation. */
    public static final String AT_INVOKE = "INVOKE";
}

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

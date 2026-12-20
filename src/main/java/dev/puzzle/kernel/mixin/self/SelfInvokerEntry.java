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
 * One {@code @Invoker} generated member recorded by the native injector.
 *
 * @param generatedMethodName method name emitted onto the target class
 * @param targetMethodName   target private/protected method name
 * @param targetMethodDesc   target method descriptor, or {@code null} to match by name only
 */
public record SelfInvokerEntry(String generatedMethodName, String targetMethodName,
                               String targetMethodDesc) {
}

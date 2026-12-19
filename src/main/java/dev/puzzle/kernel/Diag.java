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

/** Central diagnostic switch. Verbose output is opt-in per category via a system property: {@code -Dpuzzle.debug.&lt;category&gt;=true}. */
public final class Diag {

    private Diag() {
    }

    /** True when {@code -Dpuzzle.debug.<category>=true} is set. */
    public static boolean enabled(String category) {
        return Boolean.getBoolean("puzzle.debug." + category);
    }
}

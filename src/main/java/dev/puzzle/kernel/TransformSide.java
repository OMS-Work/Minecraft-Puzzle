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

/** Logical side a class is being loaded for. */
public enum TransformSide {
    CLIENT,
    DEDICATED_SERVER;

    /** Reads {@code puzzle.side} (set by {@code Bootstrap}); anything but "client" is server. */
    public static TransformSide fromProperty(String side) {
        return "client".equalsIgnoreCase(side) ? CLIENT : DEDICATED_SERVER;
    }

    public static TransformSide current() {
        return fromProperty(System.getProperty("puzzle.side"));
    }
}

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

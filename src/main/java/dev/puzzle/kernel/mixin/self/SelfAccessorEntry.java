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
 * One {@code @Accessor} generated member recorded by the native injector.
 *
 * @param generatedMethodName method name emitted onto the target class
 * @param fieldName          target field name
 * @param fieldDesc          field descriptor, or {@code null} to resolve from the target class
 * @param setter             true for a setter accessor, false for a getter
 */
public record SelfAccessorEntry(String generatedMethodName, String fieldName, String fieldDesc,
                                boolean setter) {
}

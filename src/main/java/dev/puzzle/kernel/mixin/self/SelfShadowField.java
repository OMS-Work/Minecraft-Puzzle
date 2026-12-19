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
 * One {@code @Shadow} field recorded by the native injector.
 *
 * <p>Shadow fields are resolved against the existing target class members; the injector verifies
 * a matching field is present instead of copying a synthetic declaration into the target.</p>
 *
 * @param name    field name
 * @param desc    field descriptor
 * @param isFinal whether the shadowed field is declared final on the target
 */
public record SelfShadowField(String name, String desc, boolean isFinal) {
}

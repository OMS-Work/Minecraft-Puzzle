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
package dev.puzzle.compat;

/** Applies the Fabric custom category to a freshly registered vanilla game rule key. */
final class CustomCategoryCompat {

    private CustomCategoryCompat() {
    }

    static void apply(Object key, Object category) {
        try {
            var extensions = Class.forName("net.fabricmc.fabric.impl.gamerule.RuleKeyExtensions");
            if (!extensions.isInstance(key)) {
                return;
            }
            extensions.getMethod("fabric_setCustomCategory",
                    Class.forName("net.fabricmc.fabric.api.gamerule.v1.CustomGameRuleCategory"))
                    .invoke(key, category);
        } catch (Throwable ignored) {
            // best effort: the category is cosmetic
        }
    }
}

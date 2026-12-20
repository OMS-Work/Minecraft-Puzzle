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

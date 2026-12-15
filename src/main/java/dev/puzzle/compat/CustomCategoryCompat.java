/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

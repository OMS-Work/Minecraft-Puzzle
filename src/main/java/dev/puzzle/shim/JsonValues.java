/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.shim;

import com.google.gson.JsonElement;
import net.fabricmc.loader.api.metadata.CustomValue;

/** Chooses the matching {@link CustomValue} adapter for a json element. */
final class JsonValues {

    private JsonValues() {
    }

    static CustomValue of(JsonElement element) {
        if (element != null && element.isJsonArray()) {
            return new JsonArrayValue(element.getAsJsonArray());
        }
        return new JsonCustomValue(element);
    }
}

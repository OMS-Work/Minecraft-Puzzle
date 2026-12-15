/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.shim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import net.fabricmc.loader.api.metadata.CustomValue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** {@link CustomValue.CvArray} view of a json array from {@code fabric.mod.json}'s {@code custom} block. */
final class JsonArrayValue implements CustomValue.CvArray {

    private final JsonArray array;

    JsonArrayValue(JsonArray array) {
        this.array = array;
    }

    @Override
    public CvType getType() {
        return CvType.ARRAY;
    }

    @Override
    public CustomValue.CvArray getAsArray() {
        return this;
    }

    @Override
    public Collection<CustomValue> getValues() {
        List<CustomValue> values = new ArrayList<>();
        for (JsonElement entry : array) {
            values.add(JsonValues.of(entry));
        }
        return values;
    }
}

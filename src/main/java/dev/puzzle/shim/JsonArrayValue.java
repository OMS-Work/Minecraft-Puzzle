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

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
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.metadata.CustomValue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Adapts a json element of {@code fabric.mod.json}'s {@code custom} block to Fabric's API. */
final class JsonCustomValue implements CustomValue, CustomValue.CvObject {

    private final JsonElement element;

    JsonCustomValue(JsonElement element) {
        this.element = element;
    }

    @Override
    public CvType getType() {
        if (element == null || element.isJsonNull()) {
            return CvType.NULL;
        }
        if (element.isJsonObject()) {
            return CvType.OBJECT;
        }
        if (element.isJsonArray()) {
            return CvType.ARRAY;
        }
        if (element.getAsJsonPrimitive().isBoolean()) {
            return CvType.BOOLEAN;
        }
        if (element.getAsJsonPrimitive().isNumber()) {
            return CvType.NUMBER;
        }
        return CvType.STRING;
    }

    @Override
    public String getAsString() {
        return element.getAsString();
    }

    @Override
    public Number getAsNumber() {
        return element.getAsNumber();
    }

    @Override
    public boolean getAsBoolean() {
        return element.getAsBoolean();
    }

    @Override
    public CustomValue.CvObject getAsObject() {
        return this;
    }

    @Override
    public Map<String, CustomValue> asMap() {
        Map<String, CustomValue> values = new LinkedHashMap<>();
        if (element != null && element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            for (String key : object.keySet()) {
                values.put(key, JsonValues.of(object.get(key)));
            }
        }
        return values;
    }

    @Override
    public Collection<String> keySet() {
        return asMap().keySet();
    }

    @Override
    public CustomValue get(String key) {
        if (element == null || !element.isJsonObject()) {
            return null;
        }
        JsonObject object = element.getAsJsonObject();
        return object.has(key) ? JsonValues.of(object.get(key)) : null;
    }

}

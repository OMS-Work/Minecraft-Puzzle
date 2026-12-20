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
package dev.puzzle.adapter.fabric;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Read-only view over {@code fabric.mod.json}. Tolerant: bad fields never abort the whole jar. */
public record FabricMeta(String id, String version, String name, String environment,
                         Map<String, List<String>> entrypoints, Map<String, String> depends,
                         List<String> mixins, String accessWidener,
                         Map<String, String> entrypointAdapters, Map<String, String> languageAdapters) {

    public static final String METADATA = "fabric.mod.json";

    public static FabricMeta read(Path jar) throws Exception {
        String json;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry entry = zip.getEntry(METADATA);
            try (InputStream in = zip.getInputStream(entry)) {
                json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        String id = root.has("id") ? root.get("id").getAsString() : "unknown";
        String version = root.has("version") ? root.get("version").getAsString() : "0";
        String name = root.has("name") ? root.get("name").getAsString() : id;
        String environment = root.has("environment") ? root.get("environment").getAsString() : "*";

        Map<String, List<String>> entrypoints = new LinkedHashMap<>();
        Map<String, String> entrypointAdapters = new LinkedHashMap<>();
        if (root.has("entrypoints") && root.get("entrypoints").isJsonObject()) {
            for (Map.Entry<String, JsonElement> point : root.getAsJsonObject("entrypoints").entrySet()) {
                List<String> classes = new ArrayList<>();
                JsonElement value = point.getValue();
                if (value.isJsonArray()) {
                    for (JsonElement element : value.getAsJsonArray()) {
                        String cls = entrypoint(element);
                        if (cls != null) {
                            classes.add(cls);
                            putAdapter(entrypointAdapters, point.getKey(), cls, element);
                        }
                    }
                } else {
                    String cls = entrypoint(value);
                    if (cls != null) {
                        classes.add(cls);
                        putAdapter(entrypointAdapters, point.getKey(), cls, value);
                    }
                }
                entrypoints.put(point.getKey(), classes);
            }
        }
        Map<String, String> languageAdapters = new LinkedHashMap<>();
        if (root.has("languageAdapters") && root.get("languageAdapters").isJsonObject()) {
            for (Map.Entry<String, JsonElement> adapter : root.getAsJsonObject("languageAdapters").entrySet()) {
                if (adapter.getValue().isJsonPrimitive()) {
                    languageAdapters.put(adapter.getKey(), adapter.getValue().getAsString());
                }
            }
        }

        Map<String, String> depends = new LinkedHashMap<>();
        if (root.has("depends") && root.get("depends").isJsonObject()) {
            for (Map.Entry<String, JsonElement> dep : root.getAsJsonObject("depends").entrySet()) {
                depends.put(dep.getKey(), dep.getValue().isJsonPrimitive() ? dep.getValue().getAsString() : "*");
            }
        }

        List<String> mixins = new ArrayList<>();
        if (root.has("mixins")) {
            JsonArray array = root.getAsJsonArray("mixins");
            for (JsonElement element : array) {
                if (element.isJsonPrimitive()) {
                    mixins.add(element.getAsString());
                } else if (element.isJsonObject() && element.getAsJsonObject().has("config")) {
                    mixins.add(element.getAsJsonObject().get("config").getAsString());
                }
            }
        }
        String accessWidener = root.has("accessWidener") && root.get("accessWidener").isJsonPrimitive()
                ? root.get("accessWidener").getAsString() : null;
        return new FabricMeta(id, version, name, environment, entrypoints, depends, mixins, accessWidener,
                entrypointAdapters, languageAdapters);
    }

    private static void putAdapter(Map<String, String> adapters, String kind, String value, JsonElement element) {
        String adapter = entrypointAdapter(element);
        if (adapter != null && !adapter.isBlank() && !"default".equals(adapter)) {
            adapters.put(kind + "\u0000" + value, adapter);
        }
    }

    private static String entrypointAdapter(JsonElement element) {
        if (element != null && element.isJsonObject() && element.getAsJsonObject().has("adapter")) {
            JsonElement adapter = element.getAsJsonObject().get("adapter");
            return adapter.isJsonPrimitive() ? adapter.getAsString() : null;
        }
        return null;
    }

    private static String entrypoint(JsonElement element) {
        if (element == null) {
            return null;
        }
        if (element.isJsonPrimitive()) {
            return element.getAsString();
        }
        if (element.isJsonObject() && element.getAsJsonObject().has("value")) {
            JsonElement value = element.getAsJsonObject().get("value");
            return value.isJsonPrimitive() ? value.getAsString() : null;
        }
        return null;
    }
}

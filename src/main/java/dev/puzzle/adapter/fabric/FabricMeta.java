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
                         List<String> mixins, String accessWidener) {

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
        if (root.has("entrypoints") && root.get("entrypoints").isJsonObject()) {
            for (Map.Entry<String, JsonElement> point : root.getAsJsonObject("entrypoints").entrySet()) {
                List<String> classes = new ArrayList<>();
                JsonElement value = point.getValue();
                if (value.isJsonArray()) {
                    for (JsonElement element : value.getAsJsonArray()) {
                        String cls = entrypoint(element);
                        if (cls != null) {
                            classes.add(cls);
                        }
                    }
                } else {
                    String cls = entrypoint(value);
                    if (cls != null) {
                        classes.add(cls);
                    }
                }
                entrypoints.put(point.getKey(), classes);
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
        return new FabricMeta(id, version, name, environment, entrypoints, depends, mixins, accessWidener);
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

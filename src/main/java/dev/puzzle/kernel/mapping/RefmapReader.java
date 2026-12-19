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
package dev.puzzle.kernel.mapping;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Refmap reader: parses Mixin refmap JSON shipped inside a mod jar.
 *
 * <p>Ported from the Fabric adapter's {@code FabricMixinSupport}. A refmap maps a mixin class
 * (internal name) to its Yarn-reference -> intermediary-reference entries. Both the legacy
 * {@code mappings} section and the {@code data.<namespace>} section are merged; a broken config or
 * refmap never aborts the remap.</p>
 */
public final class RefmapReader {

    private RefmapReader() {
    }

    /** Reads every refmap referenced by a top-level mixin config in the jar. */
    public static Map<String, Map<String, String>> read(ZipFile zip) {
        Map<String, Map<String, String>> out = new HashMap<>();
        var entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            String name = entry.getName();
            if (!name.endsWith(".json") || name.contains("/")) {
                continue;
            }
            try (InputStream in = zip.getInputStream(entry)) {
                String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                if (!json.contains("\"refmap\"")) {
                    continue;
                }
                JsonObject config = JsonParser.parseString(json).getAsJsonObject();
                if (!config.has("refmap")) {
                    continue;
                }
                ZipEntry refmapEntry = zip.getEntry(config.get("refmap").getAsString());
                if (refmapEntry == null) {
                    continue;
                }
                try (InputStream rm = zip.getInputStream(refmapEntry)) {
                    merge(out, rm.readAllBytes());
                }
            } catch (Throwable ignored) {
                // a broken config/refmap must not stop the mod from being remapped
            }
        }
        return out;
    }

    private static void merge(Map<String, Map<String, String>> out, byte[] json) {
        JsonObject root = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
        if (!root.has("mappings")) {
            return;
        }
        mergeSection(out, root, "mappings");
        if (root.has("data") && root.get("data").isJsonObject()) {
            for (Map.Entry<String, JsonElement> namespace : root.getAsJsonObject("data").entrySet()) {
                if (namespace.getValue().isJsonObject()) {
                    mergeSection(out, namespace.getValue().getAsJsonObject(), null);
                }
            }
        }
    }

    private static void mergeSection(Map<String, Map<String, String>> out, JsonObject root,
                                     String section) {
        JsonObject mappings = section == null ? root : (root.has(section) ? root.getAsJsonObject(section) : null);
        if (mappings == null) {
            return;
        }
        for (Map.Entry<String, JsonElement> mixin : mappings.entrySet()) {
            if (!mixin.getValue().isJsonObject()) {
                continue;
            }
            Map<String, String> entries = out.computeIfAbsent(mixin.getKey(), k -> new LinkedHashMap<>());
            for (Map.Entry<String, JsonElement> ref : mixin.getValue().getAsJsonObject().entrySet()) {
                if (ref.getValue().isJsonPrimitive()) {
                    entries.put(ref.getKey(), ref.getValue().getAsString());
                }
            }
        }
    }
}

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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModMetadata;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.jar.JarFile;

/** ModMetadata backed by the mod jar's {@code fabric.mod.json}. Only the identity fields and the {@code custom} block are read; everything else keeps the interface's safe defaults. */
public final class ShimMetadata implements ModMetadata {

    private static final Map<Path, Map<String, CustomValue>> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    private final String id;
    private final String name;
    private final String version;
    private final Path jar;

    public ShimMetadata(String id, String name, String version, Path jar) {
        this.id = id;
        this.name = name;
        this.version = version;
        this.jar = jar;
    }

    public ShimMetadata(String id) {
        this(id, id, "1.0.0", null);
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Version getVersion() {
        return Version.parse(version);
    }

    @Override
    public boolean containsCustomValue(String key) {
        return custom().containsKey(key);
    }

    @Override
    public CustomValue getCustomValue(String key) {
        return custom().get(key);
    }

    @Override
    public Map<String, CustomValue> getCustomValues() {
        return custom();
    }

    private Map<String, CustomValue> custom() {
        if (jar == null || !Files.isRegularFile(jar)) {
            return Map.of();
        }
        return CACHE.computeIfAbsent(jar, ShimMetadata::readCustom);
    }

    private static Map<String, CustomValue> readCustom(Path jar) {
        Map<String, CustomValue> values = new LinkedHashMap<>();
        try (JarFile file = new JarFile(jar.toFile())) {
            var entry = file.getJarEntry("fabric.mod.json");
            if (entry == null) {
                return values;
            }
            String json;
            try (var stream = file.getInputStream(entry)) {
                json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
            JsonElement root = JsonParser.parseString(json);
            if (!root.isJsonObject()) {
                return values;
            }
            JsonObject object = root.getAsJsonObject();
            if (!object.has("custom") || !object.get("custom").isJsonObject()) {
                return values;
            }
            JsonObject custom = object.getAsJsonObject("custom");
            for (String key : custom.keySet()) {
                values.put(key, JsonValues.of(custom.get(key)));
            }
        } catch (Throwable ignored) {
            // a malformed manifest must not break metadata lookups
        }
        return values;
    }
}

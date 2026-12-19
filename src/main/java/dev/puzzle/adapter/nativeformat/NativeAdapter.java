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
package dev.puzzle.adapter.nativeformat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.puzzle.adapter.AdapterContext;
import dev.puzzle.adapter.ModAdapter;
import dev.puzzle.adapter.ModDescriptor;
import dev.puzzle.adapter.Platform;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Puzzle's own format: {@code META-INF/puzzle.mod.json}. */
public final class NativeAdapter implements ModAdapter, dev.puzzle.kernel.spi.PlatformAdapter {

    public static final String METADATA = "META-INF/puzzle.mod.json";

    @Override
    public String id() {
        return Platform.PUZZLE.id();
    }

    @Override
    public dev.puzzle.kernel.spi.RegistryMode registryMode() {
        // Puzzle's own format registers eagerly from entrypoints, like Fabric.
        return dev.puzzle.kernel.spi.RegistryMode.EAGER;
    }

    @Override
    public Platform platform() {
        return Platform.PUZZLE;
    }

    @Override
    public boolean matches(Path jar) {
        return hasEntry(jar, METADATA);
    }

    @Override
    public ModDescriptor read(Path jar, AdapterContext context) throws Exception {
        String json;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry entry = zip.getEntry(METADATA);
            try (InputStream in = zip.getInputStream(entry)) {
                json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        String id = root.get("id").getAsString();
        String version = root.has("version") ? root.get("version").getAsString() : "0";
        String name = root.has("name") ? root.get("name").getAsString() : id;

        Map<String, List<String>> entrypoints = new LinkedHashMap<>();
        if (root.has("entrypoints")) {
            JsonObject points = root.getAsJsonObject("entrypoints");
            for (Map.Entry<String, JsonElement> point : points.entrySet()) {
                List<String> classes = new ArrayList<>();
                JsonElement value = point.getValue();
                if (value.isJsonArray()) {
                    for (JsonElement element : value.getAsJsonArray()) {
                        classes.add(element.getAsString());
                    }
                } else {
                    classes.add(value.getAsString());
                }
                entrypoints.put(point.getKey(), classes);
            }
        }

        Map<String, String> depends = new LinkedHashMap<>();
        if (root.has("depends")) {
            for (Map.Entry<String, JsonElement> dep : root.getAsJsonObject("depends").entrySet()) {
                depends.put(dep.getKey(), dep.getValue().getAsString());
            }
        }

        List<String> mixins = new ArrayList<>();
        if (root.has("mixins")) {
            JsonArray array = root.getAsJsonArray("mixins");
            for (JsonElement element : array) {
                mixins.add(element.getAsString());
            }
        }
        return new ModDescriptor(id, version, name, Platform.PUZZLE, jar,
                entrypoints, depends, mixins, List.of(), "");
    }

    private static boolean hasEntry(Path jar, String name) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return zip.getEntry(name) != null;
        } catch (Exception e) {
            return false;
        }
    }
}

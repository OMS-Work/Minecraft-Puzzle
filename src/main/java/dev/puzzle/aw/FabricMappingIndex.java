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
package dev.puzzle.aw;

import net.fabricmc.mappingio.MappingReader;
import net.fabricmc.mappingio.tree.MemoryMappingTree;

import java.nio.file.Files;
import java.nio.file.Path;

/** Lazily loads the composed intermediary -> Mojmap tiny mapping used to translate access wideners. */
public final class FabricMappingIndex {

    private static MemoryMappingTree tree;
    private static boolean loaded;

    private FabricMappingIndex() {
    }

    private static synchronized void ensure() {
        if (loaded) {
            return;
        }
        loaded = true;
        String property = System.getProperty("puzzle.mappingsTiny", "");
        if (property.isBlank()) {
            return;
        }
        Path path = Path.of(property);
        if (!Files.isRegularFile(path)) {
            System.out.println("[Puzzle] access widener: mapping file missing at " + path);
            return;
        }
        try {
            MemoryMappingTree parsed = new MemoryMappingTree();
            MappingReader.read(path, parsed);
            tree = parsed;
            System.out.println("[Puzzle] access widener: mapping loaded from " + path);
        } catch (Throwable failure) {
            System.out.println("[Puzzle] access widener: mapping load failed: " + failure);
            tree = null;
        }
    }

    public static String mapClass(String intermediary) {
        ensure();
        if (tree == null) {
            return intermediary;
        }
        try {
            var mapping = tree.getClass(intermediary);
            if (mapping == null) {
                return intermediary;
            }
            String mapped = dst(mapping);
            return mapped == null ? intermediary : mapped;
        } catch (Throwable ignored) {
            return intermediary;
        }
    }

    public static String mapMethod(String owner, String name, String descriptor) {
        ensure();
        if (tree == null) {
            return name;
        }
        try {
            var classMapping = tree.getClass(owner);
            if (classMapping == null) {
                return name;
            }
            var method = classMapping.getMethod(name, descriptor);
            if (method == null) {
                return name;
            }
            String mapped = dst(method);
            return mapped == null ? name : mapped;
        } catch (Throwable ignored) {
            return name;
        }
    }

    public static String mapField(String owner, String name, String descriptor) {
        ensure();
        if (tree == null) {
            return name;
        }
        try {
            var classMapping = tree.getClass(owner);
            if (classMapping == null) {
                return name;
            }
            var field = classMapping.getField(name, descriptor);
            if (field == null) {
                return name;
            }
            String mapped = dst(field);
            return mapped == null ? name : mapped;
        } catch (Throwable ignored) {
            return name;
        }
    }

    private static String dst(Object element) {
        String source = null;
        try {
            java.lang.reflect.Method srcMethod = element.getClass().getMethod("getSrcName");
            srcMethod.setAccessible(true);
            source = String.valueOf(srcMethod.invoke(element));
        } catch (Throwable ignored) {
            // no source accessor
        }
        for (int index = 0; index < 2; index++) {
            try {
                java.lang.reflect.Method method = element.getClass().getMethod("getDstName", int.class);
                method.setAccessible(true);
                Object value = method.invoke(element, index);
                if (value != null && !value.toString().isBlank() && !value.toString().equals(source)) {
                    return value.toString();
                }
            } catch (Throwable ignored) {
                // try the next namespace index
            }
        }
        return null;
    }

    public static String mapDescriptor(String descriptor) {
        StringBuilder out = new StringBuilder(descriptor.length());
        int index = 0;
        while (index < descriptor.length()) {
            char c = descriptor.charAt(index);
            if (c == 'L') {
                int end = descriptor.indexOf(';', index);
                if (end < 0) {
                    return descriptor;
                }
                String internal = descriptor.substring(index + 1, end);
                out.append('L').append(mapClass(internal)).append(';');
                index = end + 1;
            } else {
                out.append(c);
                index++;
            }
        }
        return out.toString();
    }
}

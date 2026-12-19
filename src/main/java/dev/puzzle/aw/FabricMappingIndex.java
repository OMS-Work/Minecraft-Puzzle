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

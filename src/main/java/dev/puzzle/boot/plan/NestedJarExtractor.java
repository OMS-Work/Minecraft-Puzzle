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
package dev.puzzle.boot.plan;

import dev.puzzle.adapter.AdapterContext;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Extracts jar-in-jar / jarjar nested libraries from mod jars into a content-addressed cache. */
public final class NestedJarExtractor {

    private NestedJarExtractor() {
    }

    public static void extract(Path jar, Path cache, List<Path> out, Set<String> seen, int depth,
                               AdapterContext context) {
        if (depth > 2 || jar == null || !java.nio.file.Files.isRegularFile(jar)) {
            return;
        }
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry[] entries = zip.stream()
                    .filter(entry -> entry.getName().endsWith(".jar")
                            && (entry.getName().startsWith("META-INF/jars/")
                            || entry.getName().startsWith("META-INF/jarjar/")))
                    .toArray(ZipEntry[]::new);
            for (ZipEntry entry : entries) {
                byte[] data = zip.getInputStream(entry).readAllBytes();
                String hash = java.util.HexFormat.of().formatHex(
                        java.security.MessageDigest.getInstance("SHA-256").digest(data));
                java.nio.file.Files.createDirectories(cache);
                Path target = cache.resolve(hash + ".jar");
                if (!java.nio.file.Files.isRegularFile(target)) {
                    java.nio.file.Files.write(target, data);
                }
                Path usable = target;
                boolean fabricModule = false;
                try (ZipFile check = new ZipFile(target.toFile())) {
                    fabricModule = check.getEntry("fabric.mod.json") != null;
                    if (!fabricModule) {
                        fabricModule = check.stream().anyMatch(e -> e.getName().endsWith(".mixins.json"));
                    }
                } catch (Throwable ignored) {
                }
                if (fabricModule && context != null) {
                    try {
                        usable = dev.puzzle.adapter.fabric.FabricRemapper.ensure(target, context);
                        System.out.println("[Puzzle] nested jar remapped: " + entry.getName()
                                + " -> " + usable.getFileName());
                    } catch (Throwable failure) {
                        System.out.println("[Puzzle] nested jar remap failed for " + entry.getName()
                                + ": " + failure);
                        usable = target;
                    }
                }
                if (seen.add(hash)) {
                    out.add(usable);
                }
                extract(target, cache, out, seen, depth + 1, context);
            }
        } catch (Throwable ignored) {
            // a broken nested jar must not abort startup
        }
    }
}

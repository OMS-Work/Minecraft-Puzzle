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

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

import dev.puzzle.kernel.mapping.GameClassIndex;
import dev.puzzle.kernel.mapping.MappingLookup;
import dev.puzzle.kernel.mapping.MixinSelectorRewriter;
import dev.puzzle.kernel.mapping.RefmapReader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Fabric ships mixin annotations with <em>Yarn</em> names plus a refmap that maps them to
 * intermediary. Puzzle's remapper works intermediary -> Mojmap, so annotations are first rewritten
 * to intermediary with the refmap, then tiny-remapper's MixinExtension takes them the rest of the way.
 *
 * <p>Thin adapter delegator: the lookup index, refmap parsing, selector rewriting and game-class
 * index live in {@link dev.puzzle.kernel.mapping}. This class only keeps jar orchestration, refmap
 * config stripping and class-version capping.</p>
 */
public final class FabricMixinSupport {

    private static volatile Lookup runtimeLookup;
    private static volatile boolean runtimeLookupLoaded;

    private FabricMixinSupport() {
    }

    /**
     * Rewrites intermediary selectors left in a mixin class loaded from a non-Fabric jar (for
     * example NeoForge mods compiled against a Fabric mapping set without a refmap). Bytecode
     * references are already Mojmap in those jars; only annotation selectors need mapping.
     */
    public static byte[] rewriteRuntimeMixinSelectors(byte[] bytes) {
        Lookup lookup = runtimeLookup();
        if (lookup == null) {
            return bytes;
        }
        return MixinSelectorRewriter.rewriteRuntimeMixinSelectors(bytes, lookup.delegate());
    }

    private static Lookup runtimeLookup() {
        if (runtimeLookupLoaded) {
            return runtimeLookup;
        }
        synchronized (FabricMixinSupport.class) {
            if (runtimeLookupLoaded) {
                return runtimeLookup;
            }
            runtimeLookupLoaded = true;
            String path = System.getProperty("puzzle.mappingsTiny");
            if (path != null) {
                Path tiny = Path.of(path);
                if (Files.isRegularFile(tiny)) {
                    try {
                        runtimeLookup = Lookup.load(tiny);
                    } catch (IOException failure) {
                        System.out.println("[Puzzle] runtime mixin selector mapping unavailable: " + failure);
                    }
                }
            }
            return runtimeLookup;
        }
    }

    /** Indexes game class methods so bare inject selectors can be resolved to an overload. */
    static void loadGameIndex(Path gameJar) {
        GameClassIndex.index(gameJar);
    }

    static java.util.List<String[]> methodsOf(String internalName) {
        return GameClassIndex.methodsOf(internalName);
    }

    /** Intermediary -> Mojmap lookup facade backed by the kernel {@link MappingLookup}. */
    static final class Lookup {
        private final MappingLookup delegate;

        private Lookup(MappingLookup delegate) {
            this.delegate = delegate;
        }

        static Lookup load(Path tiny) throws IOException {
            return new Lookup(MappingLookup.load(tiny));
        }

        MappingLookup delegate() {
            return delegate;
        }
    }

    /** Reads every refmap referenced by a top-level mixin config in the jar. */
    static Map<String, Map<String, String>> readRefmaps(ZipFile zip) {
        return RefmapReader.read(zip);
    }

    /**
     * Writes a copy of the mod jar where mixin annotations use intermediary references and mixin
     * configs no longer reference a refmap.
     */
    static Path preprocess(Path modJar, Path cacheDir, String key,
                           Map<String, Map<String, String>> refmaps, Lookup lookup) throws IOException {
        Map<String, String> globalRefs = new LinkedHashMap<>();
        for (Map<String, String> entries : refmaps.values()) {
            globalRefs.putAll(entries);
        }
        Path target = cacheDir.resolve(key + ".mixins.jar");
        try (ZipFile zip = new ZipFile(modJar.toFile());
             ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(target))) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName();
                byte[] data;
                try (InputStream in = zip.getInputStream(entry)) {
                    data = in.readAllBytes();
                }
                if (name.endsWith(".class")) {
                    String internal = name.substring(0, name.length() - 6);
                    Map<String, String> classRefs = refmaps.get(internal);
                    Map<String, String> refs;
                    if (classRefs == null || classRefs.isEmpty()) {
                        refs = globalRefs;
                    } else {
                        refs = new LinkedHashMap<>(globalRefs);
                        refs.putAll(classRefs);
                    }
                    if (refs != null && !refs.isEmpty()) {
                        data = MixinSelectorRewriter.rewriteClass(data, refs, lookup.delegate());
                    } else {
                        data = MixinSelectorRewriter.rewriteClass(data, Map.of(), lookup.delegate());
                    }
                    data = capClassVersion(data);
                } else if (name.endsWith(".json") && !name.contains("/") && data.length < 1 << 20) {
                    String json = new String(data, StandardCharsets.UTF_8);
                    if (json.contains("\"refmap\"")) {
                        data = json.replaceAll("\"refmap\"\\s*:\\s*\"[^\"]*\"\\s*,?", "")
                                .replaceAll(",\\s*}", "}")
                                .getBytes(StandardCharsets.UTF_8);
                    }
                }
                out.putNextEntry(new ZipEntry(name));
                out.write(data);
                out.closeEntry();
            }
        }
        return target;
    }

    /** Mixin 0.8.7's ASM only understands up to Java 20 class files; cap newer mod classes. */
    private static byte[] capClassVersion(byte[] data) {
        if (data != null && data.length > 8) {
            int major = ((data[6] & 0xFF) << 8) | (data[7] & 0xFF);
            if (major > 61) {
                data[6] = 0;
                data[7] = 61;
            }
        }
        return data;
    }

    static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // best effort
        }
    }

    @SuppressWarnings("unused")
    private static void write(java.io.OutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.UTF_8));
    }
}

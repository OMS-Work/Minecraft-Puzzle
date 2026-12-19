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

import dev.puzzle.adapter.AdapterContext;
import dev.puzzle.kernel.mapping.KernelRemapper;
import dev.puzzle.kernel.mapping.MappingLookup;
import net.fabricmc.tinyremapper.OutputConsumerPath;
import net.fabricmc.tinyremapper.TinyRemapper;
import net.fabricmc.tinyremapper.TinyUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Remaps a Fabric mod jar from intermediary to Mojmap, with a content-addressed cache. */
public final class FabricRemapper {

    /** Bump when the remap pipeline changes so stale cached jars are not reused. */
    private static final String PIPELINE_VERSION = "46";

    private FabricRemapper() {
    }

    /** Jars already compiled against Mojmap (e.g. built for Puzzle) must not be remapped. */
    private static boolean hasMixinConfig(Path jar) {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            return zip.stream().anyMatch(entry -> entry.getName().endsWith(".mixins.json"));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean usesIntermediary(Path jar) throws IOException {
        byte[][] markers = {
                "net/minecraft/class_".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                "method_".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                "field_".getBytes(java.nio.charset.StandardCharsets.UTF_8),
                "comp_".getBytes(java.nio.charset.StandardCharsets.UTF_8),
        };
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!entry.getName().endsWith(".class")) {
                    continue;
                }
                byte[] bytes;
                try (var in = zip.getInputStream(entry)) {
                    bytes = in.readAllBytes();
                }
                for (byte[] marker : markers) {
                    if (indexOf(bytes, marker) >= 0) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static int indexOf(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i <= haystack.length - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    public static Path ensure(Path modJar, AdapterContext context) throws IOException {
        if (!usesIntermediary(modJar) && !hasMixinConfig(modJar)) {
            return modJar;
        }
        Path tiny = FabricMappings.ensure(context);
        Path cacheDir = context.cacheDir().resolve("fabric");
        Files.createDirectories(cacheDir);
        String key = PIPELINE_VERSION + "-" + sha1(modJar) + "-" + Files.size(tiny);
        Path target = cacheDir.resolve(key + ".jar");
        if (Files.isRegularFile(target)) {
            return target;
        }

        // Rewrite mixin annotation strings before remapping: Yarn (via refmap) -> intermediary -> Mojmap.
        // Doing it ourselves keeps the final strings stable; tiny-remapper only touches bytecode.
        FabricMixinSupport.Lookup lookup = FabricMixinSupport.Lookup.load(tiny);
        FabricMixinSupport.loadGameIndex(context.gameJar());
        Path input = modJar;
        boolean preprocessed = false;
        try (ZipFile zip = new ZipFile(modJar.toFile())) {
            Map<String, Map<String, String>> refmaps = FabricMixinSupport.readRefmaps(zip);
            input = FabricMixinSupport.preprocess(modJar, cacheDir, key, refmaps, lookup);
            preprocessed = true;
        }

        TinyRemapper remapper = TinyRemapper.newRemapper()
                .withMappings(TinyUtils.createTinyMappingProvider(tiny, "intermediary", "named"))
                .ignoreConflicts(true)
                .build();
        // Unique temp files: several loaders/threads may remap the same jar concurrently.
        Path tmp = Files.createTempFile(cacheDir, key + "-", ".tmp.jar");
        Path unsigned = Files.createTempFile(cacheDir, key + "-", ".unsigned.jar");
        Files.deleteIfExists(tmp);
        Files.deleteIfExists(unsigned);
        try {
            // The deobfuscated game jar is the class path: tiny-remapper needs the hierarchy to
            // rewrite overrides correctly.
            remapper.readClassPath(context.gameJar());
            remapper.readInputs(input);
            try (OutputConsumerPath output = new OutputConsumerPath.Builder(tmp)
                    .assumeArchive(true)
                    .build()) {
                output.addNonClassFiles(input);
                remapper.apply(output);
            }
        } finally {
            remapper.finish();
            if (preprocessed) {
                FabricMixinSupport.deleteQuietly(input);
            }
        }
        cleanup(tmp, unsigned, lookup.delegate());
        Files.move(unsigned, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.deleteIfExists(tmp);
        System.out.println("[Puzzle] remapped Fabric mod " + modJar.getFileName() + " -> " + target.getFileName());
        return target;
    }

    /** Remaps {@code modJar} with an arbitrary tiny file (used by Puzzle+ cross-version translation). */
    public static Path remapWith(Path modJar, Path tiny, Path cacheDir, Path gameJar, Path target, String key)
            throws IOException {
        FabricMixinSupport.Lookup lookup = FabricMixinSupport.Lookup.load(tiny);
        FabricMixinSupport.loadGameIndex(gameJar);
        Path input = modJar;
        boolean preprocessed = false;
        try (ZipFile zip = new ZipFile(modJar.toFile())) {
            Map<String, Map<String, String>> refmaps = FabricMixinSupport.readRefmaps(zip);
            input = FabricMixinSupport.preprocess(modJar, cacheDir, key, refmaps, lookup);
            preprocessed = true;
        }
        TinyRemapper remapper = TinyRemapper.newRemapper()
                .withMappings(TinyUtils.createTinyMappingProvider(tiny, "intermediary", "named"))
                .ignoreConflicts(true)
                .build();
        // Unique temp files: several loaders/threads may remap the same jar concurrently.
        Path tmp = Files.createTempFile(cacheDir, key + "-", ".tmp.jar");
        Path unsigned = Files.createTempFile(cacheDir, key + "-", ".unsigned.jar");
        Files.deleteIfExists(tmp);
        Files.deleteIfExists(unsigned);
        try {
            remapper.readClassPath(gameJar);
            remapper.readInputs(input);
            try (OutputConsumerPath output = new OutputConsumerPath.Builder(tmp)
                    .assumeArchive(true)
                    .build()) {
                output.addNonClassFiles(input);
                remapper.apply(output);
            }
        } finally {
            remapper.finish();
            if (preprocessed) {
                FabricMixinSupport.deleteQuietly(input);
            }
        }
        cleanup(tmp, unsigned, lookup.delegate());
        Files.move(unsigned, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.deleteIfExists(tmp);
        return target;
    }

    /**
     * Safety net: tiny-remapper occasionally leaves interface/record members with their intermediary
     * names. Map any remaining {@code method_*}/{@code field_*} through the unique-name index and
     * strip signatures in the same pass.
     */
    private static void cleanup(Path input, Path output, MappingLookup lookup) throws IOException {
        try (ZipInputStream in = new ZipInputStream(Files.newInputStream(input));
             ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(output))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                String name = entry.getName();
                if (name.equalsIgnoreCase("META-INF/MANIFEST.MF")
                        || (name.startsWith("META-INF/") && (name.endsWith(".SF") || name.endsWith(".DSA")
                        || name.endsWith(".RSA") || name.endsWith(".EC")))) {
                    continue;
                }
                byte[] data = in.readAllBytes();
                if (name.endsWith(".class")) {
                    data = KernelRemapper.remap(data, lookup);
                }
                out.putNextEntry(new ZipEntry(name));
                out.write(data);
                out.closeEntry();
            }
            java.util.jar.Manifest manifest = new java.util.jar.Manifest();
            manifest.getMainAttributes().put(java.util.jar.Attributes.Name.MANIFEST_VERSION, "1.0");
            out.putNextEntry(new ZipEntry("META-INF/MANIFEST.MF"));
            manifest.write(out);
            out.closeEntry();
        }
    }

    private static String sha1(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] buffer = new byte[1 << 16];
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (Exception e) {
            throw new IOException(e);
        }
    }
}

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.adapter.fabric;

import dev.puzzle.adapter.AdapterContext;
import dev.puzzle.launch.JarSanitizer;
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
    private static final String PIPELINE_VERSION = "45";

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
        cleanup(tmp, unsigned, lookup);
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
        cleanup(tmp, unsigned, lookup);
        Files.move(unsigned, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        Files.deleteIfExists(tmp);
        return target;
    }

    /**
     * Safety net: tiny-remapper occasionally leaves interface/record members with their intermediary
     * names. Map any remaining {@code method_*}/{@code field_*} through the unique-name index and
     * strip signatures in the same pass.
     */
    private static void cleanup(Path input, Path output, FabricMixinSupport.Lookup lookup) throws IOException {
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
                    data = remapLeftovers(data, lookup);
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

    private static byte[] remapLeftovers(byte[] bytes, FabricMixinSupport.Lookup lookup) {
        org.objectweb.asm.ClassReader reader = new org.objectweb.asm.ClassReader(bytes);
        org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(0);
        org.objectweb.asm.commons.Remapper remapper = new org.objectweb.asm.commons.Remapper() {
            @Override
            public String mapMethodName(String owner, String name, String descriptor) {
                return lookup.mapLeftoverMethod(name);
            }

            @Override
            public String mapFieldName(String owner, String name, String descriptor) {
                return lookup.mapLeftoverField(name);
            }

            @Override
            public String mapRecordComponentName(String owner, String name, String descriptor) {
                return lookup.mapLeftoverField(name);
            }
        };
        reader.accept(new org.objectweb.asm.commons.ClassRemapper(writer, remapper), 0);
        return rewriteStringConstants(rewriteAnnotationStrings(writer.toByteArray(), lookup), lookup);
    }

    private static byte[] rewriteStringConstants(byte[] bytes, FabricMixinSupport.Lookup lookup) {
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        new org.objectweb.asm.ClassReader(bytes).accept(node, 0);
        boolean[] changed = {false};
        for (var method : node.methods) {
            if (method.instructions == null) {
                continue;
            }
            for (var instruction : method.instructions) {
                if (instruction instanceof org.objectweb.asm.tree.LdcInsnNode ldc && ldc.cst instanceof String string) {
                    String mapped = mapLeftoverString(string, lookup);
                    if (mapped != null && !mapped.equals(string)) {
                        ldc.cst = mapped;
                        changed[0] = true;
                    }
                } else if (instruction instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode indy) {
                    // The indy name becomes the lambda's SAM method name; it must be remapped too.
                    String mapped = mapLeftoverString(indy.name, lookup);
                    if (mapped != null && !mapped.equals(indy.name)) {
                        indy.name = mapped;
                        changed[0] = true;
                    }
                }
            }
        }
        if (!changed[0]) {
            return bytes;
        }
        org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] rewriteAnnotationStrings(byte[] bytes, FabricMixinSupport.Lookup lookup) {
        org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
        new org.objectweb.asm.ClassReader(bytes).accept(node, 0);
        boolean[] changed = {false};
        rewriteAnnotationList(node.visibleAnnotations, lookup, changed);
        rewriteAnnotationList(node.invisibleAnnotations, lookup, changed);
        for (var method : node.methods) {
            rewriteAnnotationList(method.visibleAnnotations, lookup, changed);
            rewriteAnnotationList(method.invisibleAnnotations, lookup, changed);
        }
        for (var field : node.fields) {
            rewriteAnnotationList(field.visibleAnnotations, lookup, changed);
            rewriteAnnotationList(field.invisibleAnnotations, lookup, changed);
        }
        if (!changed[0]) {
            return bytes;
        }
        org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void rewriteAnnotationList(java.util.List<org.objectweb.asm.tree.AnnotationNode> annotations,
                                              FabricMixinSupport.Lookup lookup, boolean[] changed) {
        if (annotations == null) {
            return;
        }
        for (org.objectweb.asm.tree.AnnotationNode annotation : annotations) {
            if (annotation.values == null) {
                continue;
            }
            for (int i = 1; i < annotation.values.size(); i += 2) {
                Object value = annotation.values.get(i);
                if (value instanceof String string) {
                    String mapped = mapLeftoverString(string, lookup);
                    if (mapped != null && !mapped.equals(string)) {
                        annotation.values.set(i, mapped);
                        changed[0] = true;
                    }
                } else if (value instanceof java.util.List<?> list) {
                    java.util.List<Object> updated = new java.util.ArrayList<>(list.size());
                    for (Object element : list) {
                        if (element instanceof String string) {
                            String mapped = mapLeftoverString(string, lookup);
                            if (mapped != null && !mapped.equals(string)) {
                                changed[0] = true;
                            }
                            updated.add(mapped != null ? mapped : string);
                        } else {
                            updated.add(element);
                        }
                    }
                    annotation.values.set(i, updated);
                } else if (value instanceof org.objectweb.asm.tree.AnnotationNode nested) {
                    rewriteAnnotationList(java.util.List.of(nested), lookup, changed);
                }
            }
        }
    }

    private static String mapLeftoverString(String value, FabricMixinSupport.Lookup lookup) {
        String name = value;
        String suffix = "";
        int colon = value.indexOf(':');
        if (colon > 0) {
            name = value.substring(0, colon);
            suffix = value.substring(colon);
        }
        if (name.startsWith("field_")) {
            return lookup.mapField(name) + suffix;
        }
        if (name.startsWith("method_")) {
            return lookup.mapMethod(name) + suffix;
        }
        if (name.startsWith("net/minecraft/class_")) {
            return lookup.mapClass(name);
        }
        if (name.startsWith("net.minecraft.class_")) {
            return lookup.mapClass(name.replace('.', '/')).replace('/', '.');
        }
        return null;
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

/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.plus;

import dev.puzzle.adapter.AdapterContext;
import net.fabricmc.tinyremapper.OutputConsumerPath;
import net.fabricmc.tinyremapper.TinyRemapper;
import net.fabricmc.tinyremapper.TinyUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;

/**
 * Puzzle+: first-launch translation of older-version mods onto the running Minecraft version.
 *
 * <p>The source jar is never modified. Translation output is content-addressed and cached, so a
 * given mod is translated once and every later launch reuses the result.
 */
public final class PuzzlePlus {

    private static volatile boolean translatedAny;

    /** True once at least one mod jar was translated from another version. */
    public static boolean translatedAny() {
        return translatedAny;
    }

    /** Bump when the translation pipeline changes so stale cached jars are not reused. */
    private static final String PIPELINE = "1";

    private PuzzlePlus() {
    }

    public static boolean enabled() {
        return !"false".equalsIgnoreCase(System.getProperty("puzzle.plus", "true"));
    }

    /** Returns a translated jar when the mod targets an older Minecraft version, else the original. */
    public static Path translate(Path modJar, AdapterContext context, String declaredMinecraft) {
        if (declaredMinecraft == null) {
            declaredMinecraft = inferDeclared(modJar, context);
        }
        return translate(modJar, context, declaredMinecraft, false);
    }

    /**
     * Some Fabric mods omit the {@code minecraft} dependency entirely (AppleSkin is one). Detect
     * cross-version jars by looking for intermediary class ids that do not exist in the target
     * version but do exist in 1.20.1, and translate them as 1.20.1.
     */
    private static final String[] REMOVED_API_MARKERS = {
            "ClientboundCustomPayloadPacket", "ServerboundCustomPayloadPacket",
            "class_8489", "class_163", "field_41176", "class_1248"
    };

    static String inferDeclared(Path modJar, AdapterContext context) {
        System.out.println("[Puzzle+] infer source for " + modJar.getFileName());
        // Mappings are normally built later by the adapter; make sure both sides exist before
        // comparing class sets, otherwise the removed-class diff is empty and nothing is inferred.
        try {
            dev.puzzle.adapter.fabric.FabricRemapper.ensure(modJar, context);
        } catch (Throwable ignored) {
        }
        try {
            CrossVersionMappings.ensure(context.mappingsDir(), "1.20.1", context.minecraftVersion());
        } catch (Throwable ignored) {
        }
        try {
            String fileName = modJar.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
            // A jar whose file name already names a 1.21.x build is not a 1.20.1 mod, even when it
            // declares an old fabricloader floor (many modern Fabric mods use `fabric` instead of a
            // minecraft dependency, e.g. EMI 1.21.1).
            boolean namedTarget = fileName.contains("1.21");
            if (!namedTarget && oldFabricLoaderDependency(modJar)) {
                System.out.println("[Puzzle+] inferred source version 1.20.1 for " + modJar.getFileName()
                        + " (old fabricloader dependency)");
                return "1.20.1";
            }
            if (usesRemovedApi(modJar) || referencesRemovedClass(modJar, context)) {
                System.out.println("[Puzzle+] inferred source version 1.20.1 for "
                        + modJar.getFileName() + " (removed API markers)");
                return "1.20.1";
            }
            java.util.Set<String> referenced = referencedIntermediaryClasses(modJar);
            if (referenced.isEmpty()) {
                return null;
            }
            java.util.Set<String> target = intermediaryClasses(
                    context.mappingsDir().resolve("intermediary-" + context.minecraftVersion() + "-v2.tiny"));
            boolean unknown = false;
            for (String name : referenced) {
                if (!target.isEmpty() && !target.contains(name)) {
                    unknown = true;
                    break;
                }
            }
            if (!unknown) {
                return null;
            }
            java.util.Set<String> old = intermediaryClasses(
                    context.mappingsDir().resolve("plus").resolve("intermediary-1.20.1-v2.tiny"));
            for (String name : referenced) {
                if (old.contains(name) && !target.contains(name)) {
                    System.out.println("[Puzzle+] inferred source version 1.20.1 for "
                            + modJar.getFileName() + " (no minecraft dependency)");
                    return "1.20.1";
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static final java.util.Map<String, java.util.Set<String>> REMOVED_CACHE =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** Detects cross-version jars by checking for intermediary classes removed between source and target. */
    private static boolean referencesRemovedClass(Path jar, AdapterContext context) {
        try {
            String target = context.minecraftVersion();
            java.util.Set<String> removed = REMOVED_CACHE.computeIfAbsent(target, key -> {
                java.util.Set<String> sourceClasses = intermediaryClasses(
                        context.mappingsDir().resolve("plus").resolve("intermediary-1.20.1-v2.tiny"));
                java.util.Set<String> targetClasses = intermediaryClasses(
                        context.mappingsDir().resolve("intermediary-" + key + "-v2.tiny"));
                if (sourceClasses.isEmpty() || targetClasses.isEmpty()) {
                    return java.util.Set.of();
                }
                java.util.Set<String> diff = new java.util.HashSet<>(sourceClasses);
                diff.removeAll(targetClasses);
                return diff;
            });
            if (removed.isEmpty()) {
                return false;
            }
            java.util.Set<String> referenced = referencedIntermediaryClasses(jar);
            if (referenced.size() < 20) {
                return false;
            }
            int hits = 0;
            for (String name : referenced) {
                if (removed.contains(name)) {
                    hits++;
                }
            }
            // A handful of compatibility references is normal; older jars reference a whole block of
            // removed classes (AppleSkin: dozens). Require at least 3 hits and 2% of all references.
            return hits >= 3 && hits * 50 >= referenced.size();
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static final java.util.Map<String, java.util.Set<String>> TARGET_ONLY_CACHE =
            new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * True when the jar references intermediary classes that only exist in the target version
     * (added after the source version). Such a jar was compiled for the target (or newer) even if
     * its metadata also carries an old API compatibility hint.
     */
    private static boolean referencesTargetOnlyClass(Path jar, AdapterContext context, String source) {
        try {
            String target = context.minecraftVersion();
            java.util.Set<String> targetOnly = TARGET_ONLY_CACHE.computeIfAbsent(source + "->" + target, key -> {
                java.util.Set<String> sourceClasses = intermediaryClasses(
                        context.mappingsDir().resolve("plus").resolve("intermediary-" + source + "-v2.tiny"));
                java.util.Set<String> targetClasses = intermediaryClasses(
                        context.mappingsDir().resolve("intermediary-" + target + "-v2.tiny"));
                if (sourceClasses.isEmpty() || targetClasses.isEmpty()) {
                    return java.util.Set.of();
                }
                java.util.Set<String> diff = new java.util.HashSet<>(targetClasses);
                diff.removeAll(sourceClasses);
                return diff;
            });
            if (targetOnly.isEmpty()) {
                return false;
            }
            for (String name : referencedIntermediaryClasses(jar)) {
                if (targetOnly.contains(name)) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean usesRemovedApi(Path jar) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (!entry.getName().endsWith(".class")) {
                    continue;
                }
                String text;
                try (var in = zip.getInputStream(entry)) {
                    text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1);
                }
                for (String marker : REMOVED_API_MARKERS) {
                    if (text.contains(marker)) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /** A mod without a minecraft dependency but with an old fabricloader floor predates 1.21. */
    private static boolean oldFabricLoaderDependency(Path jar) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
            var entry = zip.getEntry("fabric.mod.json");
            if (entry == null) {
                return false;
            }
            String text;
            try (var in = zip.getInputStream(entry)) {
                text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            }
            com.google.gson.JsonObject root = com.google.gson.JsonParser.parseString(text).getAsJsonObject();
            if (!root.has("depends")) {
                return false;
            }
            com.google.gson.JsonObject depends = root.getAsJsonObject("depends");
            if (root.has("id")) {
                String id = root.get("id").getAsString();
                // Fabric API itself declares an old fabricloader floor but is a 1.21.1 build; never
                // infer it (or any nested fabric api module) as a 1.20.1 jar.
                if (id.startsWith("fabric-") || id.equals("fabricloader")) {
                    return false;
                }
            }
            if (depends.has("minecraft")) {
                return false;
            }
            if (!depends.has("fabricloader")) {
                return false;
            }
            String spec = depends.get("fabricloader").getAsString();
            java.util.regex.Matcher matcher = java.util.regex.Pattern
                    .compile("(\\d+)\\.(\\d+)").matcher(spec);
            if (matcher.find()) {
                int major = Integer.parseInt(matcher.group(1));
                int minor = Integer.parseInt(matcher.group(2));
                return major == 0 && minor < 15;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static java.util.Set<String> referencedIntermediaryClasses(Path jar) {
        java.util.Set<String> names = new java.util.HashSet<>();
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
            var entries = zip.entries();
            java.util.regex.Matcher matcher = java.util.regex.Pattern
                    .compile("net/minecraft/class_[0-9]+").matcher("");
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                if (!entry.getName().endsWith(".class")) {
                    continue;
                }
                byte[] bytes;
                try (var in = zip.getInputStream(entry)) {
                    bytes = in.readAllBytes();
                }
                matcher.reset(new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1));
                while (matcher.find()) {
                    names.add(matcher.group());
                }
                if (names.size() > 20000) {
                    break;
                }
            }
        } catch (Throwable ignored) {
        }
        return names;
    }

    private static java.util.Set<String> intermediaryClasses(Path tiny) {
        java.util.Set<String> names = new java.util.HashSet<>();
        if (!java.nio.file.Files.isRegularFile(tiny)) {
            return names;
        }
        try (var reader = java.nio.file.Files.newBufferedReader(tiny,
                java.nio.charset.StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("c\t")) {
                    String[] parts = line.split("\t");
                    if (parts.length >= 3) {
                        names.add(parts[2]);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return names;
    }

    private static Path translate(Path modJar, AdapterContext context, String declaredMinecraft,
                                  boolean allowRange) {
        if (!enabled() || declaredMinecraft == null) {
            return modJar;
        }
        String target = context.minecraftVersion();
        String source = allowRange ? rangeSource201(declaredMinecraft)
                : pickSource(declaredMinecraft, target);
        boolean rangeFallback = false;
        if (source == null) {
            source = rangeSource201(declaredMinecraft);
            rangeFallback = !allowRange && source != null;
        }
        if (source == null || isAtLeast(declaredMinecraft, target)) {
            return modJar;
        }
        // Open ranges such as ">=1.20.1" are also used by mods already built against 1.21.1 (their
        // metadata merely allows newer game versions). Only translate when the jar actually carries
        // API that was removed after 1.20.1; otherwise it is a native target-version build.
        if (rangeFallback && (!usesRemovedApi(modJar) && !referencesRemovedClass(modJar, context)
                || referencesTargetOnlyClass(modJar, context, source))) {
            return modJar;
        }
        try {
            Path cacheDir = context.cacheDir().resolve("plus");
            Files.createDirectories(cacheDir);
            Path targetJar = cacheDir.resolve(source + "-to-" + target + "-v10-" + sha1(modJar) + ".jar");
            if (usableJar(targetJar)) {
                return targetJar;
            }
            Files.deleteIfExists(targetJar);
            Path mappings = CrossVersionMappings.ensure(context.mappingsDir(), source, target);
            dev.puzzle.adapter.fabric.FabricRemapper.remapWith(modJar, mappings, cacheDir,
                    context.gameJar(), targetJar, targetJar.getFileName().toString());
            LegacyPacketFix.apply(targetJar);
            CrossVersionMixinFix.apply(targetJar, context.gameJar(),
                    CrossVersionMappings.selectors(mappings));
            int stripped = StripInjectAnnotations.apply(targetJar);
            if (stripped > 0) {
                System.out.println("[Puzzle+] stripped incompatible mixin injectors from " + stripped
                        + " class(es) in " + modJar.getFileName());
            }
            translatedAny = true;
        System.out.println("[Puzzle+] translated " + modJar.getFileName() + " (" + declaredMinecraft
                    + " -> " + target + ")");
            return targetJar;
        } catch (Throwable failure) {
            System.out.println("[Puzzle+] translation failed for " + modJar.getFileName() + ": " + failure);
            return modJar;
        }
    }

    /**
     * Range declarations such as "&gt;=1.20.1" are common. Only translate when the floor is 1.20.x;
     * broader ranges (1.16.x, 1.18.x, ...) come from multi-version libraries such as Fabric API
     * modules and must be left untouched.
     */
    private static String rangeSource201(String declared) {
        if (declared == null) {
            return null;
        }
        boolean range = declared.contains(">") || declared.contains("<") || declared.contains("*")
                || declared.contains("~") || declared.contains("^");
        if (!range) {
            return null;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?").matcher(declared);
        if (matcher.find() && "20".equals(matcher.group(2))) {
            String patch = matcher.group(3);
            // Only the 1.20.x line whose API matches 1.20.1; 1.20.2+ changed packet/registry APIs.
            if (patch == null || "0".equals(patch) || "1".equals(patch)) {
                return "1.20.1";
            }
        }
        return null;
    }

    /** A cache entry is only reusable when it is a complete jar with real class data. */
    private static boolean usableJar(Path jar) {
        try {
            if (!Files.isRegularFile(jar) || Files.size(jar) < 1024) {
                return false;
            }
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    java.util.zip.ZipEntry entry = entries.nextElement();
                    if (entry.getName().endsWith(".class") && entry.getSize() > 0) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * Translates a nested (jar-in-jar) library when its own metadata targets an older release.
     * Nested libraries are extracted after the outer mod is remapped, so they need a second pass.
     */
    public static Path translateNested(Path jar, AdapterContext context) {
        if (!enabled() || translatedAny == false) {
            return jar;
        }
        String name = jar.getFileName().toString();
        if (name.matches("\\d+-[0-9a-f]{20,}-\\d+\\.jar") || name.startsWith("fabric-")) {
            return jar;
        }
        String declared = declaredMinecraft(jar);
        if (declared == null || !declared.contains("1.20")) {
            return jar;
        }
        return translate(jar, context, declared, true);
    }

    /** Reads the supported Minecraft version from a nested jar's mod metadata. */
    private static String declaredMinecraft(Path jar) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(jar.toFile())) {
            java.util.zip.ZipEntry entry = zip.getEntry("fabric.mod.json");
            if (entry == null) {
                return null;
            }
            try (java.io.InputStream in = zip.getInputStream(entry)) {
                com.google.gson.JsonObject root = com.google.gson.JsonParser.parseReader(
                        new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))
                        .getAsJsonObject();
                if (!root.has("depends")) {
                    return null;
                }
                com.google.gson.JsonObject depends = root.getAsJsonObject("depends");
                if (!depends.has("minecraft")) {
                    return null;
                }
                return depends.get("minecraft").isJsonArray()
                        ? depends.getAsJsonArray("minecraft").get(0).getAsString()
                        : depends.get("minecraft").getAsString();
            }
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Range-tolerant variant used for nested libraries, which often declare ">=1.20". */
    static String pickSourceRange(String declared, String target) {
        String exact = pickSource(declared, target);
        if (exact != null) {
            return exact;
        }
        java.util.regex.Matcher range = java.util.regex.Pattern
                .compile("(\\d+\\.\\d+)(\\.\\d+)?").matcher(declared.toLowerCase(Locale.ROOT));
        while (range.find()) {
            String candidate = range.group(1) + (range.group(2) == null ? ".1" : range.group(2));
            if (!isAtLeast(candidate, target)) {
                return candidate;
            }
        }
        return null;
    }

    /** Extracts the newest version this mod supports, or null when it is not a plain version. */
    static String pickSource(String declared, String target) {
        String lowered = declared.toLowerCase(Locale.ROOT);
        if (lowered.contains("*")) {
            return null;
        }
        if (lowered.contains(">") || lowered.contains("<")) {
            return null;
        }
        String best = null;
        for (String part : lowered.split("([,\\[\\]()\\s]|\\|\\|)+")) {
            if (part.matches("\\d+\\.\\d+(\\.\\d+)?")) {
                if (best == null || compare(part, best) > 0) {
                    best = part;
                }
            }
        }
        if (best == null || isAtLeast(best, target)) {
            return null;
        }
        return best;
    }

    static boolean isAtLeast(String version, String target) {
        return compare(version, target) >= 0;
    }

    private static int compare(String left, String right) {
        String[] a = left.split("\\.");
        String[] b = right.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? number(a[i]) : 0;
            int y = i < b.length ? number(b[i]) : 0;
            if (x != y) {
                return Integer.compare(x, y);
            }
        }
        return 0;
    }

    private static int number(String text) {
        try {
            return Integer.parseInt(text.replaceAll("\\D.*", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String sha1(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            try (var in = Files.newInputStream(file)) {
                byte[] buffer = new byte[1 << 16];
                int read;
                while ((read = in.read(buffer)) > 0) {
                    digest.update(buffer, 0, read);
                }
            }
            return HexFormat.of().formatHex(digest.digest()).substring(0, 16);
        } catch (java.security.NoSuchAlgorithmException e) {
            return Integer.toHexString((int) Files.getLastModifiedTime(file).toMillis());
        }
    }
}

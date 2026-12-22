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

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import dev.puzzle.adapter.ModFiles;
import dev.puzzle.platform.forge.family.bridge.AtSrgMapper;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Fabric Access Widener support: mods declare which MC classes/members must be widened; the rules are applied while the game classes are defined. */
public final class AccessWidener {

    private static final List<String> RAW = new CopyOnWriteArrayList<>();
    private static final List<String> RAW_AT = new java.util.ArrayList<>();
    private static final Set<String> REGISTERED = ConcurrentHashMap.newKeySet();
    private static final Map<String, Rules> RULES = new ConcurrentHashMap<>();
    private static final AtSrgMapper SRG_MAPPER = AtSrgMapper.discover();
    private static final List<String> UNMAPPED_SRG = new CopyOnWriteArrayList<>();
    private static final List<String> ENUM_EXTENSIONS = new CopyOnWriteArrayList<>();
    private static boolean parsed;

    private AccessWidener() {
    }

    /** Reads access wideners / access transformers before any game class is loaded. */
    public static void scan(java.nio.file.Path modsDir) {
        if (modsDir == null || !java.nio.file.Files.isDirectory(modsDir)) {
            return;
        }
        try (var stream = java.nio.file.Files.list(modsDir)) {
            for (java.nio.file.Path jar : stream.filter(ModFiles::isModArchive).toList()) {
                scanJar(jar, 0);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void scanJar(java.nio.file.Path jar, int depth) {
        try (var zip = new java.util.zip.ZipFile(jar.toFile())) {
            try {
                var metaEntry = zip.getEntry("fabric.mod.json");
                if (metaEntry != null) {
                    String json = new String(zip.getInputStream(metaEntry).readAllBytes(),
                            java.nio.charset.StandardCharsets.UTF_8);
                    var root = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
                    if (root.has("accessWidener")) {
                        String path = root.get("accessWidener").getAsString();
                        var entry = zip.getEntry(path);
                        if (entry != null) {
                            register(new String(zip.getInputStream(entry).readAllBytes(),
                                    java.nio.charset.StandardCharsets.UTF_8));
                        }
                    }
                }
                var quiltEntry = zip.getEntry("quilt.mod.json");
                if (quiltEntry != null) {
                    String json = new String(zip.getInputStream(quiltEntry).readAllBytes(),
                            java.nio.charset.StandardCharsets.UTF_8);
                    var root = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
                    var loader = root.has("quilt_loader") && root.get("quilt_loader").isJsonObject()
                            ? root.getAsJsonObject("quilt_loader") : root;
                    String key = loader.has("access_widener") ? "access_widener"
                            : loader.has("accessWidener") ? "accessWidener" : null;
                    if (key != null && loader.get(key).isJsonPrimitive()) {
                        String path = loader.get(key).getAsString();
                        var entry = zip.getEntry(path);
                        if (entry != null) {
                            register(new String(zip.getInputStream(entry).readAllBytes(),
                                    java.nio.charset.StandardCharsets.UTF_8));
                        }
                    }
                }
            } catch (Throwable ignored) {
                // a single broken mod must not abort the scan
            }
            scanNeoForge(zip, jar.getFileName().toString());
            if (depth >= 2) {
                return;
            }
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory() || !name.endsWith(".jar")) {
                    continue;
                }
                boolean fabricJarInJar = name.startsWith("META-INF/jars/");
                boolean neoforgeJarJar = name.startsWith("META-INF/jarjar/");
                if (!fabricJarInJar && !neoforgeJarJar) {
                    continue;
                }
                java.nio.file.Path tmp = null;
                try {
                    tmp = java.nio.file.Files.createTempFile("puzzle-aw-", ".jar");
                    try (var in = zip.getInputStream(entry)) {
                        java.nio.file.Files.copy(in, tmp,
                                java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                    }
                    scanJar(tmp, depth + 1);
                } catch (Throwable ignored) {
                } finally {
                    if (tmp != null) {
                        try {
                            java.nio.file.Files.deleteIfExists(tmp);
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    /** NeoForge mods keep their access wideners in {@code META-INF/*.accesswidener} or root {@code *.accesswidener} and access transformers in {@code META-INF/accesstransformer.cfg}; read them so their… */
    private static void scanNeoForge(java.util.zip.ZipFile zip, String label) {
        try {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory()) {
                    continue;
                }
                String lowerName = name.toLowerCase(java.util.Locale.ROOT);
                if (lowerName.endsWith(".accesswidener") || lowerName.endsWith(".classtweaker")) {
                    // Fabric-style metadata sometimes points at a root-level widener; widening it is harmless and matches what Fabric Loader would apply.
                    try (var stream = zip.getInputStream(entry)) {
                        register(new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
                    }
                } else if (name.equals("META-INF/accesstransformer.cfg")) {
                    try (var stream = zip.getInputStream(entry)) {
                        String text = new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                        synchronized (AccessWidener.class) {
                            if (parsed) {
                                parseAt(text);
                            } else {
                                RAW_AT.add(text);
                            }
                        }
                        System.out.println("[Puzzle] mod access transformer registered (" + text.lines().count()
                                + " lines, " + label + ")");
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    public static void register(String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        // A Fabric mod's AW is discovered twice: once from fabric.mod.json and once by the generic *.accesswidener scan. Keep the rules but avoid duplicate parsing / log lines.
        if (!REGISTERED.add(text)) {
            return;
        }
        RAW.add(text);
        synchronized (AccessWidener.class) {
            if (parsed) {
                parse(text);
            }
        }
        System.out.println("[Puzzle] access widener registered (" + text.lines().count() + " lines)");
    }

    private static synchronized void parseIfNeeded() {
        if (parsed) {
            return;
        }
        parsed = true;
        try (var in = AccessWidener.class.getResourceAsStream("/dev/puzzle/aw/neoforge.accesstransformer.cfg")) {
            if (in != null) {
                parseAt(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            }
        } catch (Throwable ignored) {
            // bundled NeoForge access transformer is best-effort
        }
        for (String text : RAW_AT) {
            parseAt(text);
        }
        for (String text : RAW) {
            parse(text);
        }
        System.out.println("[Puzzle] access widener rules: " + RULES.size() + " classes, sample="
                + RULES.keySet().stream().limit(5).toList());
        System.out.println("[Puzzle] aw Mth rules: "
                + RULES.entrySet().stream().filter(e -> e.getKey().contains("Mth"))
                        .map(e -> e.getKey() + "=" + e.getValue().accessibleFields).toList());
        if (!UNMAPPED_SRG.isEmpty()) {
            System.out.println("[Puzzle] aw unmapped SRG members: " + UNMAPPED_SRG.size()
                    + " (kept verbatim; sample=" + UNMAPPED_SRG.stream().limit(5).toList() + ")");
        }
        if (!ENUM_EXTENSIONS.isEmpty()) {
            System.out.println("[Puzzle] class tweaker enum extensions declared: " + ENUM_EXTENSIONS);
        }
    }

    private static void parse(String text) {
        String namespace = "intermediary";
        for (String rawLine : text.split("\\R")) {
            String line = rawLine.trim();
            int hash = line.indexOf('#');
            if (hash >= 0) {
                line = line.substring(0, hash).trim();
            }
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("accessWidener") || line.startsWith("classTweaker")) {
                String[] header = line.split("\\s+");
                if (header.length >= 3) {
                    namespace = header[2].toLowerCase(java.util.Locale.ROOT);
                }
                continue;
            }
            String[] parts = line.split("\\s+");
            String action = parts[0];
            if (action.startsWith("transitive-")) {
                action = action.substring("transitive-".length());
            }
            if (parts.length < 3) {
                continue;
            }
            boolean intermediary = "intermediary".equals(namespace);
            if ("inject-interface".equals(action)) {
                String target = parts[1].replace('.', '/');
                String injected = stripGenerics(parts[2]).replace('.', '/');
                if (intermediary) {
                    target = FabricMappingIndex.mapClass(target);
                    injected = FabricMappingIndex.mapClass(injected);
                }
                if (!injected.equals(target)) {
                    RULES.computeIfAbsent(target, key -> new Rules()).injectedInterfaces.add(injected);
                }
                continue;
            }
            if ("extend-enum".equals(action)) {
                String target = parts[1].replace('.', '/');
                if (intermediary) {
                    target = FabricMappingIndex.mapClass(target);
                }
                String entry = target + "#" + parts[2];
                if (!ENUM_EXTENSIONS.contains(entry)) {
                    ENUM_EXTENSIONS.add(entry);
                }
                continue;
            }
            String kind = parts[1];
            if ("class".equals(kind)) {
                String name = parts[2].replace('.', '/');
                if (intermediary) {
                    name = FabricMappingIndex.mapClass(name);
                }
                Rules rules = RULES.computeIfAbsent(name, key -> new Rules());
                if ("accessible".equals(action)) {
                    rules.accessibleClass = true;
                } else if ("extendable".equals(action)) {
                    // Fabric AW semantics: extendable also widens access to public.
                    rules.accessibleClass = true;
                    rules.extendable = true;
                } else if ("mutable".equals(action)) {
                    rules.accessibleClass = true;
                    rules.mutableClass = true;
                }
            } else if ("method".equals(kind) && parts.length >= 5) {
                String owner = parts[2].replace('.', '/');
                String name = parts[3];
                String descriptor = parts[4];
                if (intermediary) {
                    name = FabricMappingIndex.mapMethod(owner, name, descriptor);
                    descriptor = FabricMappingIndex.mapDescriptor(descriptor);
                    owner = FabricMappingIndex.mapClass(owner);
                }
                Rules rules = RULES.computeIfAbsent(owner, key -> new Rules());
                if ("accessible".equals(action)) {
                    rules.accessibleMethods.add(name + descriptor);
                } else if ("extendable".equals(action)) {
                    // extendable implies accessible; otherwise a subclass in a mod still hits IllegalAccessError when overriding a protected/private method.
                    rules.accessibleMethods.add(name + descriptor);
                    rules.extendableMethods.add(name + descriptor);
                }
            } else if ("field".equals(kind) && parts.length >= 5) {
                String owner = parts[2].replace('.', '/');
                String name = parts[3];
                String descriptor = parts[4];
                if (intermediary) {
                    name = FabricMappingIndex.mapField(owner, name, descriptor);
                    descriptor = FabricMappingIndex.mapDescriptor(descriptor);
                    owner = FabricMappingIndex.mapClass(owner);
                }
                Rules rules = RULES.computeIfAbsent(owner, key -> new Rules());
                if ("accessible".equals(action)) {
                    rules.accessibleFields.add(name + descriptor);
                } else if ("mutable".equals(action)) {
                    // mutable implies accessible + non-final.
                    rules.accessibleFields.add(name + descriptor);
                    rules.mutableFields.add(name + descriptor);
                }
            }
        }
    }

    /** Parses Forge / NeoForge access transformers. */
    private static void parseAt(String text) {
        for (String rawLine : text.split("\\R")) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int hash = line.indexOf('#');
            String body = hash >= 0 ? line.substring(0, hash).trim() : line;
            String hint = hash >= 0 ? line.substring(hash + 1).trim() : "";
            String[] parts = body.split("\\s+");
            if (parts.length < 2) {
                continue;
            }
            String modifier = parts[0];
            boolean removeFinal = modifier.endsWith("-f");
            String action = removeFinal ? modifier.substring(0, modifier.length() - 2) : modifier;
            if (!"public".equals(action) && !"protected".equals(action)) {
                continue; // private/default/private-f restrict; Puzzle only widens
            }
            String srgOwner = parts[1].replace('.', '/');
            String owner = SRG_MAPPER.resolveOwner(srgOwner);
            Rules rules = RULES.computeIfAbsent(owner, key -> new Rules());
            if (parts.length == 2) {
                rules.accessibleClass = true;
                if (removeFinal) {
                    rules.extendable = true;
                }
                continue;
            }
            // AT packs "name(descriptor)" into a single token for methods, but plain "name" for fields.
            String member = parts[2];
            int paren = member.indexOf('(');
            if (paren >= 0) {
                String srgName = member.substring(0, paren);
                String desc = member.substring(paren);
                String mapped = SRG_MAPPER.resolveMethod(srgOwner, srgName, desc, hint);
                if (AtSrgMapper.isSrgName(srgName) && mapped.equals(srgName)) {
                    UNMAPPED_SRG.add("method " + parts[1] + " " + srgName + desc);
                }
                String mappedDesc = SRG_MAPPER.resolveDescriptor(desc);
                rules.accessibleMethods.add(mapped + mappedDesc);
                if (removeFinal) {
                    rules.extendableMethods.add(mapped + mappedDesc);
                }
            } else {
                String mapped = SRG_MAPPER.resolveField(srgOwner, member, hint);
                if (AtSrgMapper.isSrgName(member) && mapped.equals(member)) {
                    UNMAPPED_SRG.add("field " + parts[1] + " " + member);
                }
                rules.accessibleFieldsByName.add(mapped);
                if (removeFinal) {
                    rules.mutableFieldsByName.add(mapped);
                }
            }
        }
    }

    public static byte[] apply(String className, byte[] bytes) {
        if (System.getenv("PUZZLE_AW_DISABLE") != null) {
            return bytes;
        }
        parseIfNeeded();
        if (RULES.isEmpty()) {
            return bytes;
        }
        Rules rules = RULES.get(className.replace('.', '/'));
        if (rules == null) {
            return bytes;
        }
        try {
            ClassReader reader = new ClassReader(bytes);
            ClassWriter writer = new ClassWriter(0);
            ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
                @Override
                public void visit(int version, int access, String name, String signature, String superName,
                                  String[] interfaces) {
                    if (!rules.injectedInterfaces.isEmpty()) {
                        LinkedHashSet<String> merged = new LinkedHashSet<>();
                        if (interfaces != null) {
                            merged.addAll(Arrays.asList(interfaces));
                        }
                        merged.addAll(rules.injectedInterfaces);
                        interfaces = merged.toArray(new String[0]);
                    }
                    int updated = access;
                    if (rules.accessibleClass) {
                        updated = widen(updated);
                    }
                    if (rules.extendable) {
                        updated &= ~Opcodes.ACC_FINAL;
                    }
                    super.visit(version, updated, name, signature, superName, interfaces);
                }

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                                                 String[] exceptions) {
                    int updated = rules.accessibleMethods.contains(name + descriptor) ? widen(access) : access;
                    if (rules.extendableMethods.contains(name + descriptor)) {
                        updated &= ~Opcodes.ACC_FINAL;
                    }
                    return super.visitMethod(updated, name, descriptor, signature, exceptions);
                }

                @Override
                public FieldVisitor visitField(int access, String name, String descriptor, String signature,
                                               Object value) {
                    boolean accessible = rules.accessibleFields.contains(name + descriptor)
                            || rules.accessibleFieldsByName.contains(name);
                    boolean mutable = rules.mutableFields.contains(name + descriptor)
                            || rules.mutableFieldsByName.contains(name);
                    int updated = accessible ? widen(access) : access;
                    if (mutable) {
                        updated &= ~Opcodes.ACC_FINAL;
                    }
                    return super.visitField(updated, name, descriptor, signature, value);
                }
            };
            reader.accept(visitor, 0);
            System.out.println("[Puzzle] access-widened " + className);
            return writer.toByteArray();
        } catch (Throwable ignored) {
            return bytes;
        }
    }

    private static String stripGenerics(String name) {
        int generic = name.indexOf('<');
        return generic >= 0 ? name.substring(0, generic) : name;
    }

    private static int widen(int access) {
        return (access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
    }

    private static final class Rules {
        boolean accessibleClass;
        boolean extendable;
        boolean mutableClass;
        final Set<String> injectedInterfaces = new LinkedHashSet<>();
        final Set<String> accessibleMethods = new HashSet<>();
        final Set<String> extendableMethods = new HashSet<>();
        final Set<String> accessibleFields = new HashSet<>();
        final Set<String> mutableFields = new HashSet<>();
        final Set<String> accessibleFieldsByName = new HashSet<>();
        final Set<String> mutableFieldsByName = new HashSet<>();
    }
}

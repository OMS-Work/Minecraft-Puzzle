/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.adapter.fabric;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Fabric ships mixin annotations with <em>Yarn</em> names plus a refmap that maps them to
 * intermediary. Puzzle's remapper works intermediary -> Mojmap, so annotations are first rewritten
 * to intermediary with the refmap, then tiny-remapper's MixinExtension takes them the rest of the way.
 *
 * <p>Mixin configs also have their {@code refmap} entry removed: otherwise Mixin would try to remap
 * the already-Mojmap names again at runtime.</p>
 */
public final class FabricMixinSupport {

    private static final String MIXIN_ANN = "Lorg/spongepowered/asm/mixin/";
    private static final String MIXIN_EXTRAS_ANN = "Lcom/llamalad7/mixinextras/";

    private static final java.util.concurrent.ConcurrentHashMap<String, java.util.List<String[]>> GAME_METHODS =
            new java.util.concurrent.ConcurrentHashMap<>();
    private static volatile boolean gameIndexLoaded;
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
        if (bytes == null || !containsIntermediarySelector(bytes)) {
            return bytes;
        }
        Lookup lookup = runtimeLookup();
        if (lookup == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (mixinTarget(node) == null) {
            return bytes;
        }
        boolean[] changed = {false};
        String target = mixinTarget(node);
        rewrite(node.visibleAnnotations, Map.of(), lookup, target, changed);
        rewrite(node.invisibleAnnotations, Map.of(), lookup, target, changed);
        for (MethodNode method : node.methods) {
            rewrite(method.visibleAnnotations, Map.of(), lookup, target, changed);
            rewrite(method.invisibleAnnotations, Map.of(), lookup, target, changed);
        }
        for (FieldNode field : node.fields) {
            rewrite(field.visibleAnnotations, Map.of(), lookup, target, changed);
            rewrite(field.invisibleAnnotations, Map.of(), lookup, target, changed);
        }
        if (!changed[0]) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static boolean containsIntermediarySelector(byte[] bytes) {
        String text = new String(bytes, StandardCharsets.ISO_8859_1);
        return text.contains("method_") || text.contains("field_") || text.contains("class_");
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
        if (gameIndexLoaded || gameJar == null) {
            return;
        }
        synchronized (FabricMixinSupport.class) {
            if (gameIndexLoaded) {
                return;
            }
            gameIndexLoaded = true;
            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(gameJar.toFile())) {
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    var entry = entries.nextElement();
                    if (!entry.getName().endsWith(".class")) {
                        continue;
                    }
                    byte[] bytes;
                    try (var in = zip.getInputStream(entry)) {
                        bytes = in.readAllBytes();
                    }
                    org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
                    new org.objectweb.asm.ClassReader(bytes).accept(node, org.objectweb.asm.ClassReader.SKIP_CODE);
                    if (node.methods.isEmpty()) {
                        continue;
                    }
                    java.util.List<String[]> methods = new java.util.ArrayList<>();
                    for (org.objectweb.asm.tree.MethodNode method : node.methods) {
                        methods.add(new String[]{method.name, method.desc});
                    }
                    GAME_METHODS.put(node.name, methods);
                }
            } catch (Throwable ignored) {
                // best effort: synthesis is optional
            }
        }
    }

    static java.util.List<String[]> methodsOf(String internalName) {
        return GAME_METHODS.get(internalName);
    }

    /** Intermediary -> Mojmap lookups built from the composed tiny file. */
    static final class Lookup {
        final Map<String, String> classes = new HashMap<>(1 << 13);
        final Map<String, String> methods = new HashMap<>(1 << 15);
        final Map<String, String> methodDescByName = new HashMap<>(1 << 15);
        final Map<String, String> fields = new HashMap<>(1 << 14);
        /** Owner-less fallback: inherited members are referenced by the subclass in refmaps. */
        final Map<String, String> methodByName = new HashMap<>(1 << 15);
        final Set<String> ambiguousMethods = new HashSet<>();
        final Map<String, String> fieldByName = new HashMap<>(1 << 14);
        final Set<String> ambiguousFields = new HashSet<>();
        /** Descriptor-keyed fallback: owner + '|' + descriptor -> mapped member name. */
        final Map<String, String> methodByOwnerDesc = new HashMap<>(1 << 15);
        final Map<String, String> fieldByOwnerDesc = new HashMap<>(1 << 14);
        final Map<String, String> classesByName = new HashMap<>(1 << 13);

        static Lookup load(Path tiny) throws IOException {
            Lookup lookup = new Lookup();
            try (var reader = Files.newBufferedReader(tiny, StandardCharsets.UTF_8)) {
                String line;
                String owner = null;
                while ((line = reader.readLine()) != null) {
                    if (line.isBlank() || line.startsWith("#")) {
                        continue;
                    }
                    String stripped = line.stripLeading();
                    String[] parts = stripped.split("\t");
                    char kind = stripped.charAt(0);
                    if (kind == 'c' && parts.length >= 3) {
                        owner = parts[1];
                        lookup.classes.put(parts[1], parts[2]);
                    } else if (kind == 'm' && owner != null && parts.length >= 4) {
                        lookup.methods.putIfAbsent(owner + '|' + parts[2], parts[3]);
                        lookup.methodDescByName.putIfAbsent(owner + '|' + parts[2], parts[1]);
                        lookup.methodByOwnerDesc.putIfAbsent(owner + '|' + parts[1], parts[3]);
                        index(lookup.methodByName, lookup.ambiguousMethods, parts[2], parts[3]);
                    } else if (kind == 'f' && owner != null && parts.length >= 4) {
                        lookup.fields.putIfAbsent(owner + '|' + parts[2], parts[3]);
                        lookup.fieldByOwnerDesc.putIfAbsent(owner + '|' + parts[1], parts[3]);
                        index(lookup.fieldByName, lookup.ambiguousFields, parts[2], parts[3]);
                    }
                }
            }
            for (Map.Entry<String, String> entry : lookup.classes.entrySet()) {
                lookup.classesByName.putIfAbsent(entry.getValue(), entry.getKey());
            }
            return lookup;
        }

        String intermediaryOwner(String owner) {
            return classesByName.getOrDefault(owner, owner);
        }

        String fieldByDescriptor(String owner, String descriptor) {
            return fieldByOwnerDesc.get(owner + '|' + descriptor);
        }

        String toIntermediaryDescriptor(String descriptor) {
            StringBuilder out = new StringBuilder(descriptor.length());
            int i = 0;
            while (i < descriptor.length()) {
                char c = descriptor.charAt(i);
                if (c == 'L') {
                    int end = descriptor.indexOf(';', i);
                    if (end < 0) {
                        return descriptor;
                    }
                    String named = descriptor.substring(i + 1, end);
                    out.append('L').append(classesByName.getOrDefault(named, named)).append(';');
                    i = end + 1;
                } else {
                    out.append(c);
                    i++;
                }
            }
            return out.toString();
        }

        String methodByDescriptor(String owner, String descriptor) {
            return methodByOwnerDesc.get(owner + '|' + descriptor);
        }

        private static void index(Map<String, String> map, Set<String> ambiguous, String name, String mapped) {
            String previous = map.putIfAbsent(name, mapped);
            if (previous != null && !previous.equals(mapped)) {
                ambiguous.add(name);
                map.remove(name);
            }
        }

        String mapLeftoverMethod(String name) {
            if (name.startsWith("method_") || name.startsWith("comp_")) {
                return methodByName.getOrDefault(name, name);
            }
            return name;
        }

        String mapLeftoverField(String name) {
            if (name.startsWith("field_") || name.startsWith("comp_")) {
                return fieldByName.getOrDefault(name, name);
            }
            return name;
        }

        String mapClass(String internal) {
            String direct = classes.get(internal);
            if (direct != null) {
                return direct;
            }
            int dollar = internal.indexOf('$');
            if (dollar > 0) {
                String outer = classes.get(internal.substring(0, dollar));
                if (outer != null) {
                    return outer + internal.substring(dollar);
                }
            }
            return internal;
        }

        String mapMethod(String name) {
            return methodByName.getOrDefault(name, name);
        }

        String mapField(String name) {
            return fieldByName.getOrDefault(name, name);
        }

        String mapName(String owner, String name) {
            String mapped = methods.get(owner + '|' + name);
            if (mapped == null) {
                mapped = fields.get(owner + '|' + name);
            }
            if (mapped == null) {
                mapped = ambiguousMethods.contains(name) ? null : methodByName.get(name);
            }
            if (mapped == null) {
                mapped = ambiguousFields.contains(name) ? null : fieldByName.get(name);
            }
            return mapped != null ? mapped : name;
        }

        String mapDescriptor(String desc) {
            StringBuilder sb = new StringBuilder(desc.length() + 8);
            int i = 0;
            while (i < desc.length()) {
                char c = desc.charAt(i);
                if (c == 'L') {
                    int end = desc.indexOf(';', i);
                    if (end < 0) {
                        sb.append(desc, i, desc.length());
                        break;
                    }
                    sb.append('L').append(mapClass(desc.substring(i + 1, end))).append(';');
                    i = end + 1;
                } else {
                    sb.append(c);
                    i++;
                }
            }
            return sb.toString();
        }

        /** Maps one mixin reference, keeping its shape; {@code owner} is the mixin target if known. */
        String mapRef(String ref, String owner) {
            if (ref == null || ref.isEmpty()) {
                return ref;
            }
            if (ref.startsWith("method_") || ref.startsWith("field_")) {
                boolean wildcard = ref.endsWith("*");
                String base = wildcard ? ref.substring(0, ref.length() - 1) : ref;
                String ownerKey = intermediaryOwner(owner);
                String mapped = mapName(ownerKey, base);
                if (mapped != null && !mapped.equals(base)) {
                    if (wildcard) {
                        return mapped + "*";
                    }
                    String desc = methodDescByName.get(ownerKey + '|' + base);
                    return desc != null ? mapped + mapDescriptor(desc) : mapped;
                }
            }
            if (ref.indexOf('.') > 0 && ref.indexOf(';') < 0 && ref.indexOf('(') < 0) {
                return mapClass(ref.replace('.', '/')).replace('/', '.');
            }
            // Slashed internal class name (e.g. @Mixin targets = "net/minecraft/class_4019$class_4024").
            if (ref.indexOf('/') > 0 && ref.indexOf(';') < 0 && ref.indexOf('(') < 0) {
                return mapClass(ref);
            }
            String ownerPart = owner;
            String rest = ref;
            boolean explicitOwner = false;
            if (ref.startsWith("L") && ref.indexOf(';') > 0) {
                int semi = ref.indexOf(';');
                ownerPart = ref.substring(1, semi);
                rest = ref.substring(semi + 1);
                explicitOwner = true;
            }
            if (rest.isEmpty()) {
                return "L" + mapClass(ownerPart) + ";";
            }
            int paren = rest.indexOf('(');
            if (paren > 0) {
                String name = rest.substring(0, paren);
                String desc = rest.substring(paren);
                String mappedName = ownerPart != null ? mapName(ownerPart, name) : name;
                String prefix = explicitOwner ? "L" + mapClass(ownerPart) + ";" : "";
                return prefix + mappedName + mapDescriptor(desc);
            }
            int colon = rest.indexOf(':');
            if (colon > 0) {
                String name = rest.substring(0, colon);
                String desc = rest.substring(colon + 1);
                String mappedName = ownerPart != null ? mapName(ownerPart, name) : name;
                String prefix = explicitOwner ? "L" + mapClass(ownerPart) + ";" : "";
                return prefix + mappedName + ':' + mapDescriptor(desc);
            }
            return ownerPart != null ? mapName(ownerPart, rest) : rest;
        }
    }

    /** mixin class (internal name) -> (Yarn reference -> intermediary reference) */
    static Map<String, Map<String, String>> readRefmaps(ZipFile zip) {
        Map<String, Map<String, String>> out = new HashMap<>();
        var entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            String name = entry.getName();
            if (!name.endsWith(".json") || name.contains("/")) {
                continue;
            }
            try (InputStream in = zip.getInputStream(entry)) {
                String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                if (!json.contains("\"refmap\"")) {
                    continue;
                }
                JsonObject config = JsonParser.parseString(json).getAsJsonObject();
                if (!config.has("refmap")) {
                    continue;
                }
                ZipEntry refmapEntry = zip.getEntry(config.get("refmap").getAsString());
                if (refmapEntry == null) {
                    continue;
                }
                try (InputStream rm = zip.getInputStream(refmapEntry)) {
                    merge(out, rm.readAllBytes());
                }
            } catch (Throwable ignored) {
                // a broken config/refmap must not stop the mod from being remapped
            }
        }
        return out;
    }

    private static void merge(Map<String, Map<String, String>> out, byte[] json) {
        JsonObject root = JsonParser.parseString(new String(json, StandardCharsets.UTF_8)).getAsJsonObject();
        if (!root.has("mappings")) {
            return;
        }
        mergeSection(out, root, "mappings");
        if (root.has("data") && root.get("data").isJsonObject()) {
            for (Map.Entry<String, JsonElement> namespace : root.getAsJsonObject("data").entrySet()) {
                if (namespace.getValue().isJsonObject()) {
                    mergeSection(out, namespace.getValue().getAsJsonObject(), null);
                }
            }
        }
    }

    private static void mergeSection(Map<String, Map<String, String>> out, JsonObject root, String section) {
        JsonObject mappings = section == null ? root : (root.has(section) ? root.getAsJsonObject(section) : null);
        if (mappings == null) {
            return;
        }
        for (Map.Entry<String, JsonElement> mixin : mappings.entrySet()) {
            if (!mixin.getValue().isJsonObject()) {
                continue;
            }
            Map<String, String> entries = out.computeIfAbsent(mixin.getKey(), k -> new LinkedHashMap<>());
            for (Map.Entry<String, JsonElement> ref : mixin.getValue().getAsJsonObject().entrySet()) {
                if (ref.getValue().isJsonPrimitive()) {
                    entries.put(ref.getKey(), ref.getValue().getAsString());
                }
            }
        }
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
                        data = rewriteClass(data, refs, lookup);
                    } else {
                        data = rewriteClass(data, Map.of(), lookup);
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

    private static byte[] rewriteClass(byte[] bytes, Map<String, String> refs, Lookup lookup) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean[] changed = {false};
        String target = mixinTarget(node);
        String mappedTarget = target == null ? null : lookup.mapClass(target);
        fixEmptyAccessors(node, refs, lookup, mappedTarget, changed);
        rewrite(node.visibleAnnotations, refs, lookup, target, changed);
        rewrite(node.invisibleAnnotations, refs, lookup, target, changed);
        for (MethodNode method : node.methods) {
            rewrite(method.visibleAnnotations, refs, lookup, target, changed);
            rewrite(method.invisibleAnnotations, refs, lookup, target, changed);
        }
        for (FieldNode field : node.fields) {
            rewrite(field.visibleAnnotations, refs, lookup, target, changed);
            rewrite(field.invisibleAnnotations, refs, lookup, target, changed);
        }
        // Synthesis must run after name mapping so selectors are in the named namespace.
        synthesizeInjectSelectors(node, mappedTarget, lookup, changed);
        if (!changed[0]) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void synthesizeInjectSelectors(ClassNode node, String target, Lookup lookup, boolean[] changed) {
        if (target == null || !target.startsWith("net/minecraft/")) {
            return;
        }
        java.util.List<String[]> methods = methodsOf(target);
        if (methods == null || methods.isEmpty()) {
            return;
        }
        for (MethodNode handler : node.methods) {
            AnnotationNode inject = findAnnotation(handler.visibleAnnotations, "/injection/Inject;");
            if (inject == null) {
                inject = findAnnotation(handler.invisibleAnnotations, "/injection/Inject;");
            }
            if (inject == null) {
                inject = findMixinExtras(handler.visibleAnnotations);
            }
            if (inject == null) {
                inject = findMixinExtras(handler.invisibleAnnotations);
            }
            if (inject == null || inject.values == null) {
                continue;
            }
            for (int i = 0; i + 1 < inject.values.size(); i += 2) {
                if (!"method".equals(inject.values.get(i))) {
                    continue;
                }
                Object value = inject.values.get(i + 1);
                if (value instanceof String selector) {
                    String resolved = resolveSelector(selector, handler, methods, lookup);
                    if (resolved != null && !resolved.equals(selector)) {
                        inject.values.set(i + 1, resolved);
                        changed[0] = true;
                    }
                } else if (value instanceof java.util.List<?> list) {
                    java.util.List<Object> updated = new java.util.ArrayList<>(list.size());
                    boolean listChanged = false;
                    for (Object element : list) {
                        if (element instanceof String selector) {
                            String resolved;
                            try {
                                resolved = resolveSelector(selector, handler, methods, lookup);
                            } catch (Throwable failure) {
                                System.out.println("[Puzzle] resolve error: " + failure);
                                resolved = null;
                            }
                            if (resolved != null && !resolved.equals(selector)) {
                                listChanged = true;
                                updated.add(resolved);
                                continue;
                            }
                        }
                        updated.add(element);
                    }
                    if (listChanged) {
                        inject.values.set(i + 1, updated);
                        changed[0] = true;
                    }
                }
            }
        }
    }

    private static String resolveSelector(String selector, MethodNode handler, java.util.List<String[]> methods, Lookup lookup) {
        if (selector.indexOf('(') >= 0) {
            return null;
        }
        org.objectweb.asm.Type[] handlerArgs = org.objectweb.asm.Type.getArgumentTypes(handler.desc);
        int count = handlerArgs.length;
        while (count > 0) {
            String last = handlerArgs[count - 1].getInternalName();
            if (last.endsWith("CallbackInfo") || last.endsWith("CallbackInfoReturnable")
                    || last.endsWith("/Operation")) {
                count--;
                continue;
            }
            break;
        }
        String match = null;
        int nameMatches = 0;
        for (String[] method : methods) {
            if (!method[0].equals(selector)) {
                continue;
            }
            nameMatches++;
            org.objectweb.asm.Type[] targetArgs = org.objectweb.asm.Type.getArgumentTypes(method[1]);
            if (targetArgs.length != count) {
                continue;
            }
            boolean same = true;
            for (int i = 0; i < count; i++) {
                if (!targetArgs[i].getDescriptor().equals(
                        lookup.mapDescriptor(handlerArgs[i].getDescriptor()))) {
                    same = false;
                    break;
                }
            }
            if (!same) {
                continue;
            }
            if (match != null) {
                return null; // ambiguous
            }
            match = selector + method[1];
        }
        return match;
    }

    private static void fixEmptyAccessors(ClassNode node, Map<String, String> refs, Lookup lookup,
                                          String target, boolean[] changed) {
        if (target == null || !target.startsWith("net/minecraft/")) {
            return;
        }
        for (MethodNode method : node.methods) {
            AnnotationNode accessor = findAnnotation(method.visibleAnnotations, "/gen/Accessor;");
            AnnotationNode invoker = findAnnotation(method.visibleAnnotations, "/gen/Invoker;");
            if (accessor == null && invoker == null) {
                continue;
            }
            AnnotationNode annotation = accessor != null ? accessor : invoker;
            if (annotation.values != null && !annotation.values.isEmpty()) {
                continue;
            }
            String inferred = inferMemberName(method.name);
            String replacement = refs.get(inferred);
            String source = replacement != null ? replacement : inferred;
            int colon = source.indexOf(':');
            String member = colon > 0 ? source.substring(0, colon) : source;
            String mapped = accessor != null ? lookup.mapField(member) : lookup.mapMethod(member);
            if (mapped == null || mapped.equals(member)) {
                mapped = accessor != null ? lookup.mapMethod(member) : lookup.mapField(member);
            }
            if (mapped == null || mapped.equals(member)) {
                String owner = lookup.intermediaryOwner(target);
                if (accessor != null) {
                    int close = method.desc.indexOf(')');
                    if (close > 0) {
                        String fieldDesc;
                        if (method.desc.startsWith("()")) {
                            fieldDesc = method.desc.substring(2);
                        } else {
                            fieldDesc = method.desc.substring(1, close);
                        }
                        mapped = lookup.fieldByDescriptor(owner, lookup.toIntermediaryDescriptor(fieldDesc));
                    }
                } else {
                    mapped = lookup.methodByDescriptor(owner, lookup.toIntermediaryDescriptor(method.desc));
                }
            }
            if (mapped != null && !mapped.equals(member)) {
                annotation.values = new ArrayList<>();
                annotation.values.add("value");
                annotation.values.add(mapped);
                changed[0] = true;
            } else {
                System.out.println("[Puzzle] accessor unresolved: " + method.name + " " + method.desc
                        + " target=" + target + " owner=" + lookup.intermediaryOwner(target));
            }
        }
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

    private static AnnotationNode findMixinExtras(List<AnnotationNode> annotations) {
        if (annotations == null || !Boolean.getBoolean("puzzle.mixins.rewriteExtras")) {
            return null;
        }
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc == null || !annotation.desc.contains("mixinextras")) {
                continue;
            }
            if (annotation.values != null && annotation.values.contains("method")) {
                return annotation;
            }
        }
        return null;
    }

    private static AnnotationNode findAnnotation(List<AnnotationNode> annotations, String needle) {
        if (annotations == null) {
            return null;
        }
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc != null && annotation.desc.contains(needle)) {
                return annotation;
            }
        }
        return null;
    }

    private static String inferMemberName(String methodName) {
        String stripped = methodName;
        int dollar = stripped.lastIndexOf('$');
        if (dollar >= 0 && dollar + 1 < stripped.length()) {
            stripped = stripped.substring(dollar + 1);
        }
        if (stripped.startsWith("set")) {
            stripped = stripped.substring(3);
        } else if (stripped.startsWith("get")) {
            stripped = stripped.substring(3);
        } else if (stripped.startsWith("is")) {
            stripped = stripped.substring(2);
        }
        if (stripped.isEmpty()) {
            return methodName;
        }
        return Character.toLowerCase(stripped.charAt(0)) + stripped.substring(1);
    }

    private static String mixinTarget(ClassNode node) {
        String target = mixinTarget(node.visibleAnnotations);
        return target != null ? target : mixinTarget(node.invisibleAnnotations);
    }

    private static String mixinTarget(List<AnnotationNode> annotations) {
        if (annotations == null) {
            return null;
        }
        for (AnnotationNode annotation : annotations) {
            if (!"Lorg/spongepowered/asm/mixin/Mixin;".equals(annotation.desc) || annotation.values == null) {
                continue;
            }
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                Object value = annotation.values.get(i + 1);
                if (value instanceof org.objectweb.asm.Type type) {
                    return type.getInternalName();
                }
                if (value instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof org.objectweb.asm.Type type) {
                    return type.getInternalName();
                }
                if (value instanceof String s && "targets".equals(annotation.values.get(i))) {
                    return s.replace('.', '/');
                }
                if (value instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof String s) {
                    return s.replace('.', '/');
                }
            }
        }
        return null;
    }

    private static void rewrite(List<AnnotationNode> annotations, Map<String, String> refs, Lookup lookup,
                                String target, boolean[] changed) {
        if (annotations == null) {
            return;
        }
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc == null
                    || !(annotation.desc.startsWith(MIXIN_ANN) || annotation.desc.startsWith(MIXIN_EXTRAS_ANN))) {
                continue;
            }
            rewriteValues(annotation, refs, lookup, target, changed);
        }
    }

    private static void rewriteValues(AnnotationNode annotation, Map<String, String> refs, Lookup lookup,
                                      String target, boolean[] changed) {
        if (annotation.values == null) {
            return;
        }
        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
            Object value = annotation.values.get(i + 1);
            if (value instanceof String string) {
                if (annotation.desc != null && annotation.desc.contains("/gen/Accessor;")
                        || annotation.desc != null && annotation.desc.contains("/gen/Invoker;")) {
                    String replacement = refs.get(string);
                    if (replacement == null) {
                        System.out.println("[Puzzle] accessor ref miss: " + string + " (refs=" + refs.size() + ")");
                    }
                    String source = replacement != null ? replacement : string;
                    String ownerKey = target == null ? null : lookup.intermediaryOwner(target);
                    int paren = source.indexOf('(');
                    int colon = source.indexOf(':');
                    String mapped = null;
                    if (paren > 0) {
                        // Refmap method reference: name(desc). Keep the descriptor for @Invoker.
                        String name = source.substring(0, paren);
                        String desc = source.substring(paren);
                        String mappedName = ownerKey != null ? lookup.mapName(ownerKey, name) : name;
                        if (mappedName == null || mappedName.equals(name)) {
                            mappedName = lookup.mapMethod(name);
                        }
                        if (mappedName == null || mappedName.equals(name)) {
                            mappedName = lookup.mapField(name);
                        }
                        if (ownerKey != null && (mappedName == null || mappedName.equals(name))) {
                            mappedName = lookup.methodByDescriptor(ownerKey, lookup.toIntermediaryDescriptor(desc));
                        }
                        if (mappedName != null && !mappedName.equals(name)) {
                            mapped = mappedName + lookup.mapDescriptor(desc);
                        }
                    } else if (colon > 0) {
                        // Field reference: name:desc.
                        String name = source.substring(0, colon);
                        String desc = source.substring(colon + 1);
                        String mappedName = ownerKey != null ? lookup.mapName(ownerKey, name) : name;
                        if (mappedName == null || mappedName.equals(name)) {
                            mappedName = lookup.mapField(name);
                        }
                        if (ownerKey != null && (mappedName == null || mappedName.equals(name))) {
                            mappedName = lookup.fieldByDescriptor(ownerKey, lookup.toIntermediaryDescriptor(desc));
                        }
                        if (mappedName != null && !mappedName.equals(name)) {
                            mapped = mappedName + ':' + lookup.mapDescriptor(desc);
                        }
                    } else if (source.startsWith("method_") || source.startsWith("field_") || source.startsWith("comp_")) {
                        String mappedName = ownerKey != null ? lookup.mapName(ownerKey, source) : source;
                        if (mappedName == null || mappedName.equals(source)) {
                            mappedName = source.startsWith("method_") ? lookup.mapMethod(source) : lookup.mapField(source);
                        }
                        if (mappedName != null && !mappedName.equals(source)) {
                            mapped = mappedName;
                        }
                    }
                    if (mapped != null) {
                        annotation.values.set(i + 1, mapped);
                        changed[0] = true;
                    }
                    continue;
                }
                if (string.startsWith("(")) {
                    String source = refs.getOrDefault(string, string);
                    String mapped = lookup.mapDescriptor(source);
                    if (mapped != null && !mapped.equals(string)) {
                        annotation.values.set(i + 1, mapped);
                        changed[0] = true;
                    }
                    continue;
                }
                String replacement = refs.get(string);
                String source = replacement != null ? shapePreserving(string, replacement) : string;
                String mapped = lookup.mapRef(source, target);
                if (mapped == null) {
                    mapped = string;
                }
                mapped = stripOwnerForInjection(annotation.desc, mapped);
                if (!mapped.equals(string)) {
                    annotation.values.set(i + 1, mapped);
                    changed[0] = true;
                }
            } else if (value instanceof List<?> list) {
                List<Object> updated = new ArrayList<>(list.size());
                for (Object element : list) {
                    if (element instanceof String string) {
                        String replacement = refs.get(string);
                        String source = replacement != null ? shapePreserving(string, replacement) : string;
                        String mapped = source.startsWith("(")
                                ? lookup.mapDescriptor(source)
                                : lookup.mapRef(source, target);
                        if (mapped == null) {
                            mapped = string;
                        }
                        mapped = stripOwnerForInjection(annotation.desc, mapped);
                        if (!mapped.equals(string)) {
                            changed[0] = true;
                        }
                        updated.add(mapped);
                    } else if (element instanceof AnnotationNode nested) {
                        rewriteValues(nested, refs, lookup, target, changed);
                        updated.add(nested);
                    } else {
                        updated.add(element);
                    }
                }
                annotation.values.set(i + 1, updated);
            } else if (value instanceof AnnotationNode nested) {
                rewriteValues(nested, refs, lookup, target, changed);
            }
        }
    }

    /**
     * Keeps the reference form of the original annotation. Mixin treats a fully qualified
     * {@code Lowner;name} in {@code @Inject(method=...)} as a target-class selector, so a bare name
     * must stay a bare name - only the owner-less member name is taken from the refmap.
     */
    private static String stripOwnerForInjection(String annotationDesc, String mapped) {
        if (annotationDesc == null || !annotationDesc.contains("/injection/") || annotationDesc.endsWith("/At;")) {
            return mapped;
        }
        int semi = mapped.indexOf(';');
        if (semi > 0 && mapped.startsWith("L")) {
            return mapped.substring(semi + 1);
        }
        return mapped;
    }

    private static String shapePreserving(String original, String mapped) {
        boolean bareName = original.indexOf(';') < 0 && original.indexOf('(') < 0;
        if (!bareName) {
            return mapped;
        }
        int semi = mapped.indexOf(';');
        // Keep the descriptor intact: a method ref such as method_6078(L...;)V contains a
        // semicolon inside its argument descriptor, so only strip when an Lowner; prefix exists.
        String result = mapped.startsWith("L") && semi > 0 ? mapped.substring(semi + 1) : mapped;
        if (result.isBlank() || result.startsWith("(")) {
            return original;
        }
        return result;
    }

    static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // best effort
        }
    }

    @SuppressWarnings("unused")
    private static void write(OutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.UTF_8));
    }
}

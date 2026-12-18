/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * Collects the interfaces that mixin classes add to their target classes.
 *
 * <p>Puzzle does not run the mixin engine for mod mixins yet, so a mod that relies on a mixin such as
 * {@code @Mixin(LivingEntity.class) class ClientLivingEntityMixin implements ClientLivingEntityExtender}
 * ends up with a target class that does not implement the interface. Renderers then fail with
 * {@code ClassCastException} on every entity of that type. This registry remembers the mixin bodies so
 * {@link MixinInterfaceInjection} can graft the interface (and its implementations) onto the target.</p>
 */
public final class MixinInterfaceRegistry {

    /** One mixin contributor: the mixin class body plus the interfaces it declares. */
    public record Contribution(String mixinInternal, List<String> interfaces, ClassNode body, String config) {
    }

    private static final Map<String, List<Contribution>> BY_TARGET = new LinkedHashMap<>();

    private MixinInterfaceRegistry() {
    }

    /** Drops contributions recorded for a config that Mixin later refused to apply. */
    public static synchronized void removeConfig(String configName) {
        if (configName == null) {
            return;
        }
        String plain = configName.endsWith(".json")
                ? configName.substring(0, configName.length() - 5) : configName;
        for (List<Contribution> list : BY_TARGET.values()) {
            list.removeIf(c -> c.config() != null
                    && (c.config().equals(configName) || c.config().equals(plain)
                        || c.config().equals(plain + ".json")));
        }
        BY_TARGET.values().removeIf(List::isEmpty);
    }

    public static List<Contribution> contributionsFor(String internalName) {
        return BY_TARGET.getOrDefault(internalName, List.of());
    }

    public static boolean isEmpty() {
        return BY_TARGET.isEmpty();
    }

    public static synchronized void scan(List<Path> jars) {
        if (!BY_TARGET.isEmpty() || jars == null || jars.isEmpty()) {
            return;
        }
        long started = System.nanoTime();
        int scanned = 0;
        int contributions = 0;
        for (Path jar : jars) {
            if (jar == null || !java.nio.file.Files.isRegularFile(jar)) {
                continue;
            }
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                Map<String, String> configs = readConfigs(zip);
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    String name = entry.getName();
                    if (!name.endsWith(".class") || entry.getSize() <= 0) {
                        continue;
                    }
                    byte[] bytes;
                    try (InputStream in = zip.getInputStream(entry)) {
                        bytes = in.readAllBytes();
                    }
                    if (!contains(bytes, "org/spongepowered/asm/mixin/Mixin")) {
                        continue;
                    }
                    scanned++;
                    contributions += parse(bytes, configs.get(nodeName(bytes)));
                }
                contributions += scanNestedJars(zip);
            } catch (Throwable ignored) {
                // A broken jar must not abort bootstrap.
            }
        }
        long millis = (System.nanoTime() - started) / 1_000_000L;
        System.out.println("[Puzzle] mixin interfaces: " + contributions + " contribution(s) for "
                + BY_TARGET.size() + " target class(es) from " + scanned + " mixin class(es) in "
                + millis + " ms");
        if (Boolean.getBoolean("puzzle.debug.mixin")) {
            System.out.println("[Puzzle] mixin interface scan jars=" + jars.size()
                    + " accessoriesJars=" + jars.stream().filter(j -> j.toString().contains(".puzzle")).count()
                    + " sample=" + jars.stream().filter(j -> j.toString().contains("3722")).toList());
            for (String probe : new String[]{"net/minecraft/world/entity/EntityType",
                    "io/wispforest/accessories/compat/config/AccessoriesConfig",
                    "net/minecraft/world/level/block/entity/BlockEntityType",
                    "io/wispforest/owo/config/ConfigWrapper", "net/minecraft/world/Container"}) {
                System.out.println("[Puzzle] mixin interface probe " + probe + " -> "
                        + contributionsFor(probe).size());
            }
        }
    }


    /**
     * Scans Fabric nested jars ({@code META-INF/jars/}) and NeoForge jar-in-jar libraries
     * ({@code META-INF/jarjar/}) for mixin classes the top level hides. Flywheel, for example,
     * ships its {@code BlockEntityType}/{@code EntityType} interface mixins inside create's
     * jarjar, and mods cast those vanilla types to the injected interfaces.
     */
    private static int scanNestedJars(ZipFile outer) {
        int found = 0;
        var entries = outer.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            String name = entry.getName();
            if ((!name.startsWith("META-INF/jars/") && !name.startsWith("META-INF/jarjar/"))
                    || !name.endsWith(".jar")) {
                continue;
            }
            try (java.util.zip.ZipInputStream nested =
                         new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(
                                 outer.getInputStream(entry).readAllBytes()))) {
                ZipEntry inner;
                while ((inner = nested.getNextEntry()) != null) {
                    if (inner.isDirectory() || !inner.getName().endsWith(".class")) {
                        continue;
                    }
                    byte[] bytes = nested.readAllBytes();
                    if (!contains(bytes, "org/spongepowered/asm/mixin/Mixin")) {
                        continue;
                    }
                    found += parse(bytes, name + "!" + inner.getName());
                }
            } catch (Throwable ignored) {
                // A broken nested jar must not abort scanning.
            }
        }
        return found;
    }

    private static boolean contains(byte[] haystack, String needle) {
        byte[] pattern = needle.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        outer:
        for (int i = 0; i <= haystack.length - pattern.length; i++) {
            for (int j = 0; j < pattern.length; j++) {
                if (haystack[i + j] != pattern[j]) {
                    continue outer;
                }
            }
            return true;
        }
        return false;
    }

    private static String nodeName(byte[] bytes) {
        return new ClassReader(bytes).getClassName();
    }

    /** Maps mixin class internal names to the config file that declares them (relative path). */
    private static Map<String, String> readConfigs(ZipFile zip) {
        Map<String, String> map = new java.util.HashMap<>();
        var entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            String name = entry.getName();
            if (!(name.endsWith(".mixins.json") || name.endsWith(".mixin.json"))) {
                continue;
            }
            try (InputStream in = zip.getInputStream(entry)) {
                String text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(text).getAsJsonObject();
                String pkg = json.has("package") ? json.get("package").getAsString() : "";
                for (String section : new String[]{"mixins", "client", "server"}) {
                    if (!json.has(section) || !json.get(section).isJsonArray()) {
                        continue;
                    }
                    for (com.google.gson.JsonElement element : json.getAsJsonArray(section)) {
                        String className = null;
                        if (element.isJsonPrimitive()) {
                            className = element.getAsString();
                        } else if (element.isJsonObject() && element.getAsJsonObject().has("name")) {
                            className = element.getAsJsonObject().get("name").getAsString();
                        }
                        if (className == null) {
                            continue;
                        }
                        String internal = (pkg.isEmpty() ? "" : pkg.replace('.', '/') + '/')
                                + className.replace('.', '/');
                        map.putIfAbsent(internal, name);
                    }
                }
            } catch (Throwable ignored) {
                // A malformed config must not abort scanning.
            }
        }
        return map;
    }

    private static int parse(byte[] bytes, String config) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
        boolean interfaceMixin = (node.access & org.objectweb.asm.Opcodes.ACC_INTERFACE) != 0;
        List<String> contributed = new ArrayList<>(node.interfaces == null ? List.of() : node.interfaces);
        if (interfaceMixin && isAccessorMixin(node)) {
            // Accessor mixins (all methods are @Accessor/@Invoker) add their own interface to the
            // target. Regular interface mixins only contribute their super-interfaces: adding the
            // mixin interface itself would make a target that the mixin extends self-referential.
            contributed.add(node.name);
        }
        if (contributed.isEmpty()) {
            return 0;
        }
        List<String> targets = new ArrayList<>();
        collectTargets(node.invisibleAnnotations, targets);
        if (targets.isEmpty()) {
            collectTargets(node.visibleAnnotations, targets);
        }
        if (targets.isEmpty()) {
            return 0;
        }
        int added = 0;
        for (String target : targets) {
            BY_TARGET.computeIfAbsent(target, ignored -> new ArrayList<>())
                    .add(new Contribution(node.name, List.copyOf(contributed), node, config));
            added++;
        }
        return added;
    }

    private static boolean isAccessorMixin(ClassNode node) {
        for (org.objectweb.asm.tree.MethodNode method : node.methods) {
            if ((method.access & org.objectweb.asm.Opcodes.ACC_SYNTHETIC) != 0) {
                continue;
            }
            if (hasAnnotation(method.invisibleAnnotations) || hasAnnotation(method.visibleAnnotations)) {
                continue;
            }
            return false;
        }
        return true;
    }

    private static boolean hasAnnotation(List<AnnotationNode> annotations) {
        if (annotations == null) {
            return false;
        }
        for (AnnotationNode annotation : annotations) {
            if ("Lorg/spongepowered/asm/mixin/gen/Accessor;".equals(annotation.desc)
                    || "Lorg/spongepowered/asm/mixin/gen/Invoker;".equals(annotation.desc)) {
                return true;
            }
        }
        return false;
    }

    private static void collectTargets(List<AnnotationNode> annotations, List<String> out) {
        if (annotations == null) {
            return;
        }
        for (AnnotationNode annotation : annotations) {
            if (!"Lorg/spongepowered/asm/mixin/Mixin;".equals(annotation.desc) || annotation.values == null) {
                continue;
            }
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                String key = String.valueOf(annotation.values.get(i));
                Object value = annotation.values.get(i + 1);
                if (key.equals("value") && value instanceof List<?> list) {
                    for (Object element : list) {
                        if (element instanceof Type type) {
                            out.add(type.getInternalName());
                        }
                    }
                } else if (key.equals("targets") && value instanceof List<?> list) {
                    for (Object element : list) {
                        if (element instanceof String text) {
                            out.add(text.replace('.', '/'));
                        }
                    }
                }
            }
        }
    }
}

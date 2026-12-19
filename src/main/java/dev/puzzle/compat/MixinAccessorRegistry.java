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
package dev.puzzle.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Collects Mixin accessor/invoker interfaces ({@code @Mixin(X) interface A { @Accessor ... }}) from every mod jar so {@link MixinAccessorInjection} can add those interfaces to the target class when it… */
public final class MixinAccessorRegistry {

    /** One accessor/invoker member declared by a mixin accessor interface. */
    public record Binding(String accessorInterface, String methodName, String memberName,
                          String descriptor, boolean invoker) {
    }

    private static final Map<String, List<Binding>> BY_TARGET = new LinkedHashMap<>();

    private MixinAccessorRegistry() {
    }

    public static List<Binding> bindingsFor(String internalName) {
        return BY_TARGET.getOrDefault(internalName, List.of());
    }

    public static boolean isEmpty() {
        return BY_TARGET.isEmpty();
    }

    /** Scans the given mod jars; safe to call once during bootstrap. */
    public static synchronized void scan(List<Path> jars) {
        if (!BY_TARGET.isEmpty() || jars == null || jars.isEmpty()) {
            return;
        }
        long started = System.nanoTime();
        int scanned = 0;
        for (Path jar : jars) {
            if (jar == null || !java.nio.file.Files.isRegularFile(jar)) {
                continue;
            }
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry entry = entries.nextElement();
                    String name = entry.getName();
                    if (!name.endsWith(".class") || entry.getSize() <= 0) {
                        continue;
                    }
                    if (!(name.contains("Accessor") || name.contains("Invoker") || name.contains("/mixin/"))) {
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
                    parse(bytes);
                }
            } catch (Throwable ignored) {
                // A broken jar must not abort bootstrap; the mixin engine reports it elsewhere.
            }
        }
        long millis = (System.nanoTime() - started) / 1_000_000L;
        System.out.println("[Puzzle] mixin accessors: " + counted() + " member(s) for "
                + BY_TARGET.size() + " target class(es) from " + scanned + " candidate class(es) in "
                + millis + " ms");
    }

    private static int counted() {
        int total = 0;
        for (List<Binding> bindings : BY_TARGET.values()) {
            total += bindings.size();
        }
        return total;
    }

    private static void parse(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_FRAMES | ClassReader.SKIP_DEBUG);
        if ((node.access & Opcodes.ACC_INTERFACE) == 0) {
            return;
        }
        List<String> targets = new ArrayList<>();
        collectTargets(node.invisibleAnnotations, targets);
        if (targets.isEmpty()) {
            collectTargets(node.visibleAnnotations, targets);
        }
        if (targets.isEmpty()) {
            return;
        }
        List<Binding> bindings = new ArrayList<>();
        for (MethodNode method : node.methods) {
            if (method.desc.startsWith("(") && method.name.equals("<clinit>") || method.name.equals("<init>")) {
                continue;
            }
            if ((method.access & Opcodes.ACC_STATIC) != 0) {
                continue;
            }
            AnnotationNode accessor = annotation(method, "/Accessor;");
            AnnotationNode invoker = annotation(method, "/Invoker;");
            if (accessor == null && invoker == null) {
                continue;
            }
            String member = accessor != null ? annotationValue(accessor) : annotationValue(invoker);
            if (member == null) {
                member = accessor != null ? fieldNameFromMethod(method.name) : invokerNameFromMethod(method.name);
            }
            int descriptor = member.indexOf(':');
            if (descriptor > 0) {
                member = member.substring(0, descriptor);
            }
            int parenthesis = member.indexOf('(');
            if (parenthesis > 0) {
                member = member.substring(0, parenthesis);
            }
            if ("<init>".equals(member) || "<clinit>".equals(member) || member.isBlank()) {
                continue;
            }
            bindings.add(new Binding(node.name, method.name, member, method.desc, invoker != null));
        }
        if (bindings.isEmpty()) {
            return;
        }
        for (String target : targets) {
            BY_TARGET.computeIfAbsent(target, key -> new ArrayList<>()).addAll(bindings);
        }
    }

    /** {@code getValidBlocks()} without an explicit name maps to the {@code validBlocks} field. */
    private static String fieldNameFromMethod(String methodName) {
        String name = methodName;
        if (name.startsWith("get") && name.length() > 3) {
            name = name.substring(3);
        } else if (name.startsWith("set") && name.length() > 3) {
            name = name.substring(3);
        } else if (name.startsWith("is") && name.length() > 2) {
            name = name.substring(2);
        }
        if (name.isEmpty()) {
            return methodName;
        }
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }

    /** Mixin convention for an {@code @Invoker} without an explicit value: {@code invokeCreate} targets {@code create}. Without this the generated method would call itself (infinite recursion). */
    private static String invokerNameFromMethod(String methodName) {
        String name = methodName;
        if (name.startsWith("invoke") && name.length() > 6) {
            name = name.substring(6);
        }
        if (name.isEmpty()) {
            return methodName;
        }
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }

    private static void collectTargets(List<AnnotationNode> annotations, List<String> out) {
        if (annotations == null) {
            return;
        }
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc == null || !annotation.desc.endsWith("/Mixin;") || annotation.values == null) {
                continue;
            }
            for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                String key = String.valueOf(annotation.values.get(i));
                Object value = annotation.values.get(i + 1);
                if ("value".equals(key) && value instanceof Type type) {
                    out.add(type.getInternalName());
                } else if ("value".equals(key) && value instanceof List<?> list) {
                    for (Object element : list) {
                        if (element instanceof Type type) {
                            out.add(type.getInternalName());
                        }
                    }
                } else if ("targets".equals(key) && value instanceof List<?> list) {
                    for (Object element : list) {
                        out.add(String.valueOf(element).replace('.', '/'));
                    }
                }
            }
        }
    }

    private static AnnotationNode annotation(MethodNode method, String suffix) {
        AnnotationNode found = firstAnnotation(method.invisibleAnnotations, suffix);
        return found != null ? found : firstAnnotation(method.visibleAnnotations, suffix);
    }

    private static AnnotationNode firstAnnotation(List<AnnotationNode> annotations, String suffix) {
        if (annotations == null) {
            return null;
        }
        for (AnnotationNode annotation : annotations) {
            if (annotation.desc != null && annotation.desc.endsWith(suffix)) {
                return annotation;
            }
        }
        return null;
    }

    private static String annotationValue(AnnotationNode annotation) {
        if (annotation.values == null) {
            return null;
        }
        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
            if ("value".equals(String.valueOf(annotation.values.get(i)))) {
                return String.valueOf(annotation.values.get(i + 1));
            }
        }
        return null;
    }

    private static boolean contains(byte[] haystack, String needle) {
        byte[] pattern = needle.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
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
}

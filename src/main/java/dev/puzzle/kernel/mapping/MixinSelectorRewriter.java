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
package dev.puzzle.kernel.mapping;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Rewrites mixin annotation selectors against a {@link MappingLookup}.
 *
 * <p>Ported from the Fabric adapter's {@code FabricMixinSupport}. Mixin annotations ship with
 * Yarn names plus a refmap; the refmap first rewrites selectors to intermediary, then the lookup
 * maps them to Mojmap. Bare inject selectors are synthesized against the indexed game method
 * pool; empty {@code @Accessor}/{@code @Invoker} values are inferred from the handler name and
 * descriptor.</p>
 *
 * <p>The rewriter is stateless per call: all mutable scratch state lives in the local
 * {@code changed} flag and the passed-in class node. It is safe to invoke concurrently with
 * distinct class inputs.</p>
 */
public final class MixinSelectorRewriter {

    private static final String MIXIN_ANN = "Lorg/spongepowered/asm/mixin/";
    private static final String MIXIN_EXTRAS_ANN = "Lcom/llamalad7/mixinextras/";

    private MixinSelectorRewriter() {
    }

    /**
     * Rewrites one mixin class: refmap-backed annotation mapping, accessor/invoker inference and
     * inject selector synthesis.
     */
    public static byte[] rewriteClass(byte[] bytes, Map<String, String> refs, MappingLookup lookup) {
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

    /**
     * Rewrites intermediary selectors left in a mixin class loaded from a non-Fabric jar (for
     * example NeoForge mods compiled against a Fabric mapping set without a refmap). Bytecode
     * references are already Mojmap in those jars; only annotation selectors need mapping.
     */
    public static byte[] rewriteRuntimeMixinSelectors(byte[] bytes, MappingLookup lookup) {
        if (bytes == null || !containsIntermediarySelector(bytes)) {
            return bytes;
        }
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
        String text = new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1);
        return text.contains("method_") || text.contains("field_") || text.contains("class_");
    }

    private static void synthesizeInjectSelectors(ClassNode node, String target, MappingLookup lookup,
                                                 boolean[] changed) {
        if (target == null || !target.startsWith("net/minecraft/")) {
            return;
        }
        List<String[]> methods = GameClassIndex.methodsOf(target);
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
                } else if (value instanceof List<?> list) {
                    List<Object> updated = new ArrayList<>(list.size());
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

    private static String resolveSelector(String selector, MethodNode handler, List<String[]> methods,
                                          MappingLookup lookup) {
        if (selector.indexOf('(') >= 0) {
            return null;
        }
        Type[] handlerArgs = Type.getArgumentTypes(handler.desc);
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
            Type[] targetArgs = Type.getArgumentTypes(method[1]);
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

    private static void fixEmptyAccessors(ClassNode node, Map<String, String> refs, MappingLookup lookup,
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
                if (value instanceof Type type) {
                    return type.getInternalName();
                }
                if (value instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Type type) {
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

    private static void rewrite(List<AnnotationNode> annotations, Map<String, String> refs,
                                MappingLookup lookup, String target, boolean[] changed) {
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

    private static void rewriteValues(AnnotationNode annotation, Map<String, String> refs,
                                      MappingLookup lookup, String target, boolean[] changed) {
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
}

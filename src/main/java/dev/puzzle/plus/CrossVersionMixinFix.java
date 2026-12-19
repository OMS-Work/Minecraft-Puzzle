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
package dev.puzzle.plus;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Fixes mixin annotation targets whose method descriptor changed between the source and target Minecraft versions (for example {@code applyEffectTick(...)V} becoming {@code ...Z}). tiny-remapper… */
final class CrossVersionMixinFix {

    private static final Set<String> METHOD_ANNOTATIONS = Set.of(
            "Lorg/spongepowered/asm/mixin/injection/Inject;",
            "Lorg/spongepowered/asm/mixin/injection/Redirect;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyVariable;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyArg;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyArgs;",
            "Lorg/spongepowered/asm/mixin/injection/ModifyConstant;",
            "Lorg/spongepowered/asm/mixin/injection/At;",
            "Lorg/spongepowered/asm/mixin/Shadow;",
            "Lorg/spongepowered/asm/mixin/Overwrite;",
            "Lorg/spongepowered/asm/mixin/gen/Accessor;",
            "Lorg/spongepowered/asm/mixin/gen/Invoker;");

    private CrossVersionMixinFix() {
    }

    static void apply(Path jar, Path gameJar, Map<String, String[]> selectors) throws IOException {
        if (!Files.isRegularFile(jar) || !Files.isRegularFile(gameJar)) {
            return;
        }
        Map<String, Set<String>> methods = new HashMap<>();
        Path temp = jar.resolveSibling(jar.getFileName() + ".mixinfix");
        int rewritten = 0;
        try (ZipFile in = new ZipFile(jar.toFile());
             ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(temp))) {
            var entries = in.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                byte[] bytes = read(in, entry);
                if (bytes != null && entry.getName().endsWith(".class")) {
                    byte[] fixed = fixClass(bytes, gameJar, methods, selectors);
                    if (fixed != bytes) {
                        rewritten++;
                        bytes = fixed;
                    }
                }
                out.putNextEntry(new ZipEntry(entry.getName()));
                if (bytes != null) {
                    out.write(bytes);
                }
                out.closeEntry();
            }
        }
        Files.move(temp, jar, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        System.out.println("[Puzzle+] fixed mixin targets in " + rewritten + " class(es) of "
                + jar.getFileName());
    }

    private static byte[] read(ZipFile zip, ZipEntry entry) throws IOException {
        if (entry.isDirectory()) {
            return new byte[0];
        }
        try (InputStream stream = zip.getInputStream(entry)) {
            return stream.readAllBytes();
        }
    }

    private static byte[] fixClass(byte[] bytes, Path gameJar, Map<String, Set<String>> cache,
                                   Map<String, String[]> selectors) {
        ClassNode node;
        try {
            node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
        } catch (RuntimeException failure) {
            return bytes;
        }
        if (node.invisibleAnnotations == null && node.visibleAnnotations == null) {
            return bytes;
        }
        Set<String> targets = mixinTargets(node);
        if (targets.isEmpty()) {
            return bytes;
        }
        boolean[] changed = {false};
        for (String target : targets) {
            Set<String> known = cache.computeIfAbsent(target, key -> signatures(gameJar, key));
            if (known.isEmpty()) {
                continue;
            }
            for (MethodNode method : node.methods) {
                for (List<AnnotationNode> list : List.of(
                        method.visibleAnnotations == null ? List.<AnnotationNode>of() : method.visibleAnnotations,
                        method.invisibleAnnotations == null ? List.<AnnotationNode>of() : method.invisibleAnnotations)) {
                    for (AnnotationNode annotation : list) {
                        rewrite(annotation, known, selectors, changed);
                    }
                }
            }
        }
        if (Boolean.getBoolean("puzzle.plus.handlers")) {
            changed[0] |= fixHandlerDescriptors(node, targets, cache, gameJar);
        }
        if (!changed[0]) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(org.objectweb.asm.ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static Set<String> mixinTargets(ClassNode node) {
        Set<String> targets = new LinkedHashSet<>();
        for (List<AnnotationNode> list : List.of(
                node.visibleAnnotations == null ? List.<AnnotationNode>of() : node.visibleAnnotations,
                node.invisibleAnnotations == null ? List.<AnnotationNode>of() : node.invisibleAnnotations)) {
            for (AnnotationNode annotation : list) {
                if (!"Lorg/spongepowered/asm/mixin/Mixin;".equals(annotation.desc)) {
                    continue;
                }
                addTargets(annotation, "value", targets);
                addTargets(annotation, "targets", targets);
                Object single = value(annotation, "target");
                if (single instanceof String text) {
                    targets.add(text);
                }
            }
        }
        return targets;
    }

    private static void addTargets(AnnotationNode annotation, String key, Set<String> out) {
        Object value = value(annotation, key);
        if (value instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof String text) {
                    out.add(text);
                } else if (item instanceof org.objectweb.asm.Type type) {
                    out.add(type.getInternalName());
                }
            }
        } else if (value instanceof org.objectweb.asm.Type type) {
            out.add(type.getInternalName());
        }
    }

    private static Object value(AnnotationNode annotation, String key) {
        if (annotation.values == null) {
            return null;
        }
        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
            if (key.equals(annotation.values.get(i))) {
                return annotation.values.get(i + 1);
            }
        }
        return null;
    }

    private static void rewrite(AnnotationNode annotation, Set<String> signatures,
                                Map<String, String[]> selectors, boolean[] changed) {
        if (annotation.values == null) {
            return;
        }
        for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
            Object value = annotation.values.get(i + 1);
            if (value instanceof String text) {
                String fixed = fixSelector(text, signatures, selectors);
                if (!fixed.equals(text)) {
                    annotation.values.set(i + 1, fixed);
                    changed[0] = true;
                }
            } else if (value instanceof List<?> list) {
                List<Object> mutable = new ArrayList<>(list);
                boolean local = false;
                for (int j = 0; j < mutable.size(); j++) {
                    if (mutable.get(j) instanceof String text) {
                        String fixed = fixSelector(text, signatures, selectors);
                        if (!fixed.equals(text)) {
                            mutable.set(j, fixed);
                            local = true;
                        }
                    }
                }
                if (local) {
                    annotation.values.set(i + 1, mutable);
                    changed[0] = true;
                }
            } else if (value instanceof AnnotationNode nested) {
                rewrite(nested, signatures, selectors, changed);
            }
        }
    }

    /** Rewrites a mixin selector. */
    private static String fixSelector(String text, Set<String> signatures, Map<String, String[]> selectors) {
        int paren = text.indexOf('(');
        if (paren <= 0) {
            return text;
        }
        String prefix = "";
        String name = text.substring(0, paren);
        int semicolon = name.lastIndexOf(';');
        if (semicolon >= 0) {
            prefix = name.substring(0, semicolon + 1);
            name = name.substring(semicolon + 1);
        }
        String desc = text.substring(paren);
        String[] mapped = selectors.get(name);
        if (mapped != null) {
            name = mapped[0];
            desc = mapped[1];
        }
        if (signatures.contains(name + desc)) {
            return prefix + name + desc;
        }
        String match = null;
        for (String signature : signatures) {
            int at = signature.indexOf('(');
            if (at > 0 && signature.startsWith(name + "(")) {
                if (match != null) {
                    return text;
                }
                match = signature.substring(at);
            }
        }
        return match == null ? prefix + name + desc : prefix + name + match;
    }


    private static final String CALLBACK_INFO =
            "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;";
    private static final String CALLBACK_INFO_RETURNABLE =
            "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;";

    /** When a target method gained a return value between versions, Mixin requires the handler to take {@code CallbackInfoReturnable} instead of {@code CallbackInfo}. Rewrites the last parameter accordingly. */
    private static boolean fixHandlerDescriptors(ClassNode node, Set<String> targets,
                                                 Map<String, Set<String>> cache, Path gameJar) {
        boolean changed = false;
        java.util.List<MethodNode> pending = new java.util.ArrayList<>();
        java.util.List<Type[]> pendingExpected = new java.util.ArrayList<>();
        java.util.List<Integer> pendingExtra = new java.util.ArrayList<>();
        for (String target : targets) {
            Set<String> known = cache.computeIfAbsent(target, key -> signatures(gameJar, key));
            if (known.isEmpty()) {
                continue;
            }
            for (MethodNode method : new java.util.ArrayList<>(node.methods)) {
                String selector = injectSelector(method);
                if (selector == null) {
                    continue;
                }
                String signature = targetSignature(selector, targets, cache, gameJar);
                if (signature == null) {
                    continue;
                }
                Type[] oldArgs = Type.getArgumentTypes(method.desc);
                if (oldArgs.length == 0 || !isCallback(oldArgs[oldArgs.length - 1])) {
                    continue;
                }
                int parenAt = signature.indexOf('(');
                Type[] targetArgs = Type.getArgumentTypes(parenAt < 0 ? "()" : signature.substring(parenAt));
                if (targetArgs == null) {
                    continue;
                }
                Type[] expected = append(targetArgs, "V".equals(Type.getReturnType(signature).getDescriptor())
                        ? CALLBACK_INFO : CALLBACK_INFO_RETURNABLE);
                Type[] oldTarget = java.util.Arrays.copyOf(oldArgs, oldArgs.length - 1);
                if (java.util.Arrays.equals(expected, oldArgs)) {
                    continue;
                }
                int extra = prefixOffset(targetArgs, oldTarget);
                if (extra < 0) {
                    // Unknown parameter change: keep the safe callback-only rewrite.
                    String returnDesc = targetReturn(selector, targets, cache, gameJar);
                    if (returnDesc != null && !returnDesc.equals("V")) {
                        method.desc = method.desc.substring(0, method.desc.length() - (CALLBACK_INFO + ")V").length())
                                + CALLBACK_INFO_RETURNABLE + ")V";
                        changed = true;
                    }
                    continue;
                }
                pending.add(method);
                pendingExpected.add(expected);
                pendingExtra.add(extra);
                changed = true;
            }
        }
        for (int i = 0; i < pending.size(); i++) {
            wrapHandler(node, pending.get(i), pendingExpected.get(i), pendingExtra.get(i));
        }
        return changed;
    }

    private static boolean isCallback(Type type) {
        String desc = type.getDescriptor();
        return CALLBACK_INFO.equals(desc) || CALLBACK_INFO_RETURNABLE.equals(desc);
    }

    private static Type[] append(Type[] args, String callback) {
        Type[] out = java.util.Arrays.copyOf(args, args.length + 1);
        out[args.length] = Type.getType(callback);
        return out;
    }

    /** Returns how many new leading parameters were inserted, or -1 when the suffix does not match. */
    private static int prefixOffset(Type[] newArgs, Type[] oldArgs) {
        if (newArgs.length < oldArgs.length) {
            return -1;
        }
        for (int extra = 0; extra <= 2 && extra + oldArgs.length <= newArgs.length; extra++) {
            boolean match = true;
            for (int i = 0; i < oldArgs.length; i++) {
                if (!newArgs[extra + i].equals(oldArgs[i])) {
                    match = false;
                    break;
                }
            }
            if (match) {
                return extra;
            }
        }
        return -1;
    }

    /** Installs a tiny wrapper with the 1.21.1 parameter list that forwards to the original body, renamed so its (still valid) local variable layout stays untouched. */
    private static void wrapHandler(ClassNode node, MethodNode method, Type[] expected, int extra) {
        String originalDesc = method.desc;
        String originalName = method.name;
        String renamed = originalName + "$$puzzle$translated";
        MethodNode copy = new MethodNode(Opcodes.ASM9, method.access, renamed, originalDesc,
                method.signature, method.exceptions.toArray(new String[0]));
        method.accept(copy);
        copy.visibleAnnotations = null;
        copy.invisibleAnnotations = null;
        copy.visibleParameterAnnotations = null;
        copy.invisibleParameterAnnotations = null;
        copy.annotationDefault = null;

        boolean isStatic = (method.access & Opcodes.ACC_STATIC) != 0;
        StringBuilder desc = new StringBuilder("(");
        for (Type type : expected) {
            desc.append(type.getDescriptor());
        }
        desc.append(')').append(Type.getReturnType(method.desc).getDescriptor());

        InsnList code = new InsnList();
        if (!isStatic) {
            code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        }
        int newSlot = isStatic ? 0 : 1;
        int oldSlot = isStatic ? 0 : 1;
        Type[] oldArgs = Type.getArgumentTypes(originalDesc);
        int[] oldArgSlots = new int[oldArgs.length];
        for (int i = 0; i < oldArgs.length; i++) {
            oldArgSlots[i] = oldSlot;
            oldSlot += oldArgs[i].getSize();
        }
        for (int i = 0; i < expected.length; i++) {
            if (i >= extra && i < extra + oldArgs.length) {
                Type type = oldArgs[i - extra];
                code.add(load(type, newSlot));
            }
            newSlot += expected[i].getSize();
        }
        code.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.name, renamed, originalDesc, false));
        code.add(new InsnNode(Type.getReturnType(method.desc).getSort() == Type.VOID ? Opcodes.RETURN : Opcodes.ARETURN));

        method.instructions = code;
        method.desc = desc.toString();
        method.name = originalName;
        method.maxLocals = 0;
        method.maxStack = 0;
        method.tryCatchBlocks = new java.util.ArrayList<>();
        method.localVariables = new java.util.ArrayList<>();
        node.methods.add(copy);
    }

    private static VarInsnNode load(Type type, int slot) {
        switch (type.getSort()) {
            case Type.BOOLEAN:
            case Type.BYTE:
            case Type.CHAR:
            case Type.SHORT:
            case Type.INT:
                return new VarInsnNode(Opcodes.ILOAD, slot);
            case Type.FLOAT:
                return new VarInsnNode(Opcodes.FLOAD, slot);
            case Type.LONG:
                return new VarInsnNode(Opcodes.LLOAD, slot);
            case Type.DOUBLE:
                return new VarInsnNode(Opcodes.DLOAD, slot);
            default:
                return new VarInsnNode(Opcodes.ALOAD, slot);
        }
    }



    private static String targetReturn(String selector, Set<String> targets,
                                       Map<String, Set<String>> cache, Path gameJar) {
        int paren = selector.indexOf('(');
        for (String target : targets) {
            Set<String> known = cache.computeIfAbsent(target, key -> signatures(gameJar, key));
            for (String signature : known) {
                if (paren < 0) {
                    if (signature.startsWith(selector + "(")) {
                        return signature.substring(signature.indexOf(')') + 1);
                    }
                } else if (signature.startsWith(selector.substring(0, paren) + "(")
                        && signature.endsWith(selector.substring(paren))) {
                    return signature.substring(signature.indexOf(')') + 1);
                }
            }
        }
        return null;
    }

    /** Number of parameters inserted in front of the old handler params (compare descriptor args). */
    private static int insertedPrefixParams(String oldDesc, String newArgs) {
        java.util.List<String> oldParams = parseArgs(oldDesc);
        java.util.List<String> newParams = parseArgs("(" + newArgs + ")V");
        if (!oldParams.isEmpty() && oldParams.get(oldParams.size() - 1).startsWith(CALLBACK_INFO)) {
            oldParams = oldParams.subList(0, oldParams.size() - 1);
        }
        int extra = newParams.size() - oldParams.size();
        if (extra <= 0) {
            return 0;
        }
        return newParams.subList(extra, newParams.size()).equals(oldParams) ? extra : 0;
    }

    private static java.util.List<String> parseArgs(String desc) {
        java.util.List<String> out = new ArrayList<>();
        int i = desc.indexOf('(') + 1;
        while (i < desc.length() && desc.charAt(i) != ')') {
            int start = i;
            while (desc.charAt(i) == '[') {
                i++;
            }
            if (desc.charAt(i) == 'L') {
                i = desc.indexOf(';', i) + 1;
            } else {
                i++;
            }
            out.add(desc.substring(start, i));
        }
        return out;
    }

    /** Shifts every local variable with index >= 1 by {@code extra} so the handler body keeps referring to its own parameters after extra leading parameters were added to the descriptor. */
    private static void shiftLocals(MethodNode method, int extra) {
        for (org.objectweb.asm.tree.AbstractInsnNode insn = method.instructions.getFirst();
             insn != null; insn = insn.getNext()) {
            if (insn instanceof org.objectweb.asm.tree.VarInsnNode var && var.var >= 1) {
                var.var += extra;
            } else if (insn instanceof org.objectweb.asm.tree.IincInsnNode inc && inc.var >= 1) {
                inc.var += extra;
            }
        }
        if (method.localVariables != null) {
            for (org.objectweb.asm.tree.LocalVariableNode local : method.localVariables) {
                if (local.index >= 1) {
                    local.index += extra;
                }
            }
        }
    }

    private static String injectSelector(MethodNode method) {
        for (List<AnnotationNode> list : List.of(
                method.visibleAnnotations == null ? List.<AnnotationNode>of() : method.visibleAnnotations,
                method.invisibleAnnotations == null ? List.<AnnotationNode>of() : method.invisibleAnnotations)) {
            for (AnnotationNode annotation : list) {
                if (!"Lorg/spongepowered/asm/mixin/injection/Inject;".equals(annotation.desc)) {
                    continue;
                }
                Object value = value(annotation, "method");
                if (value instanceof String text) {
                    return text;
                }
                if (value instanceof List<?> list2 && !list2.isEmpty() && list2.get(0) instanceof String first) {
                    return first;
                }
                Object atValue = value(annotation, "at");
                List<?> ats = atValue instanceof List<?> list3 ? list3 : List.of();
                for (Object candidate : ats) {
                    if (candidate instanceof AnnotationNode at) {
                        Object atMethod = value(at, "method");
                        if (atMethod instanceof String text) {
                            return text;
                        }
                        if (atMethod instanceof List<?> list4 && !list4.isEmpty()
                                && list4.get(0) instanceof String first) {
                            return first;
                        }
                    }
                }
            }
        }
        return null;
    }

    private static String targetSignature(String selector, Set<String> targets,
                                          Map<String, Set<String>> cache, Path gameJar) {
        int paren = selector.indexOf('(');
        String name = paren < 0 ? selector : selector.substring(0, paren);
        String desc = paren < 0 ? null : selector.substring(paren);
        String fallback = null;
        for (String target : targets) {
            Set<String> known = cache.computeIfAbsent(target, key -> signatures(gameJar, key));
            for (String signature : known) {
                int at = signature.indexOf('(');
                if (at < 0) {
                    continue;
                }
                String signatureName = signature.substring(0, at);
                if (!signatureName.equals(name)) {
                    continue;
                }
                if (desc != null && signature.substring(at).equals(desc)) {
                    return signature;
                }
                if (fallback != null) {
                    // Ambiguous overload set: keep the old descriptor rather than guessing.
                    fallback = null;
                } else {
                    fallback = signature;
                }
            }
        }
        return fallback;
    }

    private static Set<String> signatures(Path gameJar, String internalName) {
        Set<String> out = new LinkedHashSet<>();
        try (ZipFile zip = new ZipFile(gameJar.toFile())) {
            ZipEntry entry = zip.getEntry(internalName + ".class");
            if (entry == null) {
                return out;
            }
            ClassNode node = new ClassNode();
            try (InputStream stream = zip.getInputStream(entry)) {
                new ClassReader(stream.readAllBytes()).accept(node, ClassReader.SKIP_CODE);
            }
            for (MethodNode method : node.methods) {
                out.add(method.name + method.desc);
            }
        } catch (IOException ignored) {
        }
        return out;
    }
}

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
import org.objectweb.asm.Handle;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * ASM-based bytecode remapper operating on a single class.
 *
 * <p>Ported from the Fabric adapter's leftover cleanup pass. It applies:</p>
 * <ul>
 *     <li>class, field, method, record-component and descriptor remapping through the
 *         {@link MappingLookup};</li>
 *     <li>string constants and invokedynamic SAM method names left in intermediary names;</li>
 *     <li>annotation selector strings (mixin annotations and nested annotation values);</li>
 *     <li>lambda bootstrap {@link Handle} references (LambdaMetafactory / AltMetafactory) and the
 *         handles carried in bootstrap arguments.</li>
 * </ul>
 *
 * The remapper is stateless per call and its backing lookup is read-only, so concurrent remap
 * calls are safe. Running the remapper twice on the same input yields identical bytes (idempotent):
 * names that are already in the target namespace are left untouched by every lookup fallback.
 */
public final class KernelRemapper {

    /** Bootstrap method internal names for the standard lambda factories. */
    private static final String LAMBDA_METAFACTORY = "java/lang/invoke/LambdaMetafactory";
    private static final String ALT_METAFACTORY = "java/lang/invoke/AltMetafactory";

    private KernelRemapper() {
    }

    /** Remaps one class byte array through the full leftover pipeline. */
    public static byte[] remap(byte[] input, MappingLookup lookup) {
        if (input == null || input.length == 0) {
            return input;
        }
        byte[] stage = classRemap(input, lookup);
        stage = rewriteAnnotationStrings(stage, lookup);
        stage = rewriteStringConstants(stage, lookup);
        return stage;
    }

    private static byte[] classRemap(byte[] bytes, MappingLookup lookup) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(0);
        reader.accept(new ClassRemapper(writer, new AsmRemapper(lookup)), 0);
        return writer.toByteArray();
    }

    /** Remaps LDC string constants and invokedynamic SAM method names; rewrites lambda Handles. */
    static byte[] rewriteStringConstants(byte[] bytes, MappingLookup lookup) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean[] changed = {false};
        for (MethodNode method : node.methods) {
            if (method.instructions == null) {
                continue;
            }
            for (var instruction : method.instructions) {
                if (instruction instanceof LdcInsnNode ldc && ldc.cst instanceof String string) {
                    String mapped = mapLeftoverString(string, lookup);
                    if (mapped != null && !mapped.equals(string)) {
                        ldc.cst = mapped;
                        changed[0] = true;
                    }
                } else if (instruction instanceof InvokeDynamicInsnNode indy) {
                    // The indy name becomes the lambda's SAM method name; it must be remapped too.
                    String mappedName = mapLeftoverString(indy.name, lookup);
                    if (mappedName != null && !mappedName.equals(indy.name)) {
                        indy.name = mappedName;
                        changed[0] = true;
                    }
                    rewriteLambdaHandle(indy, lookup, changed);
                }
            }
        }
        if (!changed[0]) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    /** Rewrites the bootstrap Handle and argument Handles of a lambda factory invokedynamic. */
    private static void rewriteLambdaHandle(InvokeDynamicInsnNode indy, MappingLookup lookup,
                                            boolean[] changed) {
        if (indy.bsm == null) {
            return;
        }
        Handle bsm = indy.bsm;
        if (!LAMBDA_METAFACTORY.equals(bsm.getOwner()) && !ALT_METAFACTORY.equals(bsm.getOwner())) {
            return;
        }
        String mappedOwner = lookup.mapClass(bsm.getOwner());
        String mappedName = lookup.mapLeftoverMethod(bsm.getName());
        String mappedDesc = lookup.mapDescriptor(bsm.getDesc());
        if (!mappedOwner.equals(bsm.getOwner()) || !mappedName.equals(bsm.getName())
                || !mappedDesc.equals(bsm.getDesc())) {
            indy.bsm = new Handle(bsm.getTag(), mappedOwner, mappedName, mappedDesc, bsm.isInterface());
            changed[0] = true;
        }
        if (indy.bsmArgs == null) {
            return;
        }
        for (int i = 0; i < indy.bsmArgs.length; i++) {
            if (indy.bsmArgs[i] instanceof Handle handle) {
                String argOwner = lookup.mapClass(handle.getOwner());
                String argName = lookup.mapLeftoverMethod(handle.getName());
                String argDesc = lookup.mapDescriptor(handle.getDesc());
                if (!argOwner.equals(handle.getOwner()) || !argName.equals(handle.getName())
                        || !argDesc.equals(handle.getDesc())) {
                    indy.bsmArgs[i] = new Handle(handle.getTag(), argOwner, argName, argDesc,
                            handle.isInterface());
                    changed[0] = true;
                }
            } else if (indy.bsmArgs[i] instanceof Type type) {
                String mapped = lookup.mapDescriptor(type.getDescriptor());
                if (!mapped.equals(type.getDescriptor())) {
                    indy.bsmArgs[i] = Type.getType(mapped);
                    changed[0] = true;
                }
            }
        }
    }

    /** Remaps strings inside visible/invisible annotations on the class, methods and fields. */
    static byte[] rewriteAnnotationStrings(byte[] bytes, MappingLookup lookup) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean[] changed = {false};
        rewriteAnnotationList(node.visibleAnnotations, lookup, changed);
        rewriteAnnotationList(node.invisibleAnnotations, lookup, changed);
        for (MethodNode method : node.methods) {
            rewriteAnnotationList(method.visibleAnnotations, lookup, changed);
            rewriteAnnotationList(method.invisibleAnnotations, lookup, changed);
        }
        for (FieldNode field : node.fields) {
            rewriteAnnotationList(field.visibleAnnotations, lookup, changed);
            rewriteAnnotationList(field.invisibleAnnotations, lookup, changed);
        }
        if (!changed[0]) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void rewriteAnnotationList(List<AnnotationNode> annotations, MappingLookup lookup,
                                              boolean[] changed) {
        if (annotations == null) {
            return;
        }
        for (AnnotationNode annotation : annotations) {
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
                } else if (value instanceof List<?> list) {
                    List<Object> updated = new ArrayList<>(list.size());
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
                } else if (value instanceof AnnotationNode nested) {
                    rewriteAnnotationList(List.of(nested), lookup, changed);
                }
            }
        }
    }

    private static String mapLeftoverString(String value, MappingLookup lookup) {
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

    /** ASM {@link Remapper} backed by a {@link MappingLookup}. */
    private static final class AsmRemapper extends Remapper {
        private final MappingLookup lookup;

        private AsmRemapper(MappingLookup lookup) {
            this.lookup = lookup;
        }

        @Override
        public String mapType(String internalName) {
            return lookup.mapClass(internalName);
        }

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
    }

    /** Exposed for adapters that need to inspect a mapped reference without running a full remap. */
    public static String mapRef(MappingLookup lookup, String ref, String owner) {
        return lookup.mapRef(ref, owner);
    }

    /** Convenience: descriptor class-name remap through the lookup. */
    public static String mapDescriptor(MappingLookup lookup, String descriptor) {
        return lookup.mapDescriptor(descriptor);
    }
}

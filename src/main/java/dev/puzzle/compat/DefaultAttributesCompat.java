/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Fabric API's {@code DefaultAttributesMixin} swaps the vanilla immutable
 * {@code DefaultAttributes.SUPPLIERS} map for a mutable {@code HashMap} so that
 * {@code FabricDefaultAttributeRegistry.register} can add entries at runtime. Upstream Mixin does
 * not apply here, so vanilla's {@code ImmutableMap} survives and {@code put} throws
 * {@link UnsupportedOperationException} (moonlight/dummmmmmy hit this on the client). This patch
 * un-finals the field and re-assigns it to a mutable copy at the end of {@code <clinit>}.
 */
public final class DefaultAttributesCompat {

    private static final String TARGET = "net.minecraft.world.entity.ai.attributes.DefaultAttributes";
    private static final String INTERNAL = "net/minecraft/world/entity/ai/attributes/DefaultAttributes";
    private static final String FIELD = "SUPPLIERS";

    private DefaultAttributesCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!TARGET.equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        FieldNode suppliers = null;
        for (FieldNode field : node.fields) {
            if (FIELD.equals(field.name)) {
                suppliers = field;
                break;
            }
        }
        if (suppliers == null) {
            return bytes;
        }
        if ((suppliers.access & Opcodes.ACC_FINAL) != 0) {
            suppliers.access &= ~Opcodes.ACC_FINAL;
            changed = true;
        }

        for (MethodNode method : node.methods) {
            if (!"<clinit>".equals(method.name)) {
                continue;
            }
            // Append `SUPPLIERS = new HashMap<>(SUPPLIERS);` just before the RETURN.
            InsnList copy = new InsnList();
            copy.add(new TypeInsnNode(Opcodes.NEW, "java/util/HashMap"));
            copy.add(new InsnNode(Opcodes.DUP));
            copy.add(new FieldInsnNode(Opcodes.GETSTATIC, INTERNAL, FIELD, "Ljava/util/Map;"));
            copy.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/util/HashMap", "<init>",
                    "(Ljava/util/Map;)V", false));
            copy.add(new FieldInsnNode(Opcodes.PUTSTATIC, INTERNAL, FIELD, "Ljava/util/Map;"));
            var returnInsn = method.instructions.getLast();
            while (returnInsn != null && returnInsn.getOpcode() != Opcodes.RETURN) {
                returnInsn = returnInsn.getPrevious();
            }
            if (returnInsn != null) {
                method.instructions.insertBefore(returnInsn, copy);
            } else {
                method.instructions.add(copy);
                method.instructions.add(new InsnNode(Opcodes.RETURN));
            }
            changed = true;
            break;
        }

        // NeoForge removes the vanilla Bootstrap call to DefaultAttributes.validate(); it flags
        // mod entity types registered under non-MISC categories without an attribute supplier even
        // though the entity is not a LivingEntity (e.g. HBMSNTM's tnt_primed_base).
        for (MethodNode method : node.methods) {
            if ("validate".equals(method.name) && "()V".equals(method.desc)) {
                method.instructions.clear();
                method.instructions.add(new InsnNode(Opcodes.RETURN));
                method.tryCatchBlocks.clear();
                method.maxStack = 0;
                method.maxLocals = 0;
                changed = true;
                break;
            }
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: made DefaultAttributes.SUPPLIERS mutable");
        return writer.toByteArray();
    }
}

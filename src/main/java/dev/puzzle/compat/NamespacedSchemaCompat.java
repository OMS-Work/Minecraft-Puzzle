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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Vanilla {@code EntityType.Builder.build(String)} feeds its id into the datafixer registry, and
 * {@code NamespacedSchema.ensureNamespaced} dereferences it unconditionally. Fabric API's
 * {@code FabricEntityTypeBuilder.build()} passes {@code null} (it relies on Fabric's lazy datafixer
 * setup), which turns into a {@code NullPointerException} here. Substituting a placeholder keeps the
 * choice-type lookup alive; the real id is supplied by the registry a moment later.
 */
public final class NamespacedSchemaCompat {
    private static final String TARGET = "net.minecraft.util.datafix.schemas.NamespacedSchema";

    private NamespacedSchemaCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"ensureNamespaced".equals(method.name) || !"(Ljava/lang/String;)Ljava/lang/String;".equals(method.desc)) {
                continue;
            }
            LabelNode present = new LabelNode();
            org.objectweb.asm.tree.InsnList guard = new org.objectweb.asm.tree.InsnList();
            guard.add(new VarInsnNode(Opcodes.ALOAD, 0));
            guard.add(new JumpInsnNode(Opcodes.IFNONNULL, present));
            guard.add(new LdcInsnNode("puzzle:unknown"));
            guard.add(new InsnNode(Opcodes.ARETURN));
            guard.add(present);
            method.instructions.insert(guard);
            method.maxStack = Math.max(method.maxStack, 2);
            changed = true;
            break;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = frameWriter();
        node.accept(writer);
        System.out.println("[Puzzle] compat: NamespacedSchema null-guard");
        return writer.toByteArray();
    }

    private static ClassWriter frameWriter() {
        return new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String left, String right) {
                return "java/lang/Object";
            }
        };
    }
}

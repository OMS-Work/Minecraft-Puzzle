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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** NeoForge adds {@code Holder#getKey()} (unwrapKey().orElseThrow()). */
public final class HolderKeyCompat {

    private static final String TARGET = "net/minecraft/core/Holder";

    private HolderKeyCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("getKey".equals(method.name) && "()Lnet/minecraft/resources/ResourceKey;".equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "getKey",
                "()Lnet/minecraft/resources/ResourceKey;", null, null);
        InsnList code = new InsnList();
        code.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEINTERFACE, TARGET, "unwrapKey",
                "()Ljava/util/Optional;", true));
        code.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/util/Optional", "orElseThrow",
                "()Ljava/lang/Object;", false));
        code.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, "net/minecraft/resources/ResourceKey"));
        code.add(new InsnNode(Opcodes.ARETURN));
        method.instructions = code;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Holder.getKey");
        return writer.toByteArray();
    }
}

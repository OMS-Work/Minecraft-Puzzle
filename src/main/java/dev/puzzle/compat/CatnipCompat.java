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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Catnip's ServiceLoader lookup fails under the mixed class loader; fall back to known providers. */
public final class CatnipCompat {

    private static final String TARGET = "net.createmod.catnip.platform.CatnipServices";

    private CatnipCompat() {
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
        MethodNode original = null;
        for (MethodNode method : node.methods) {
            if ("load".equals(method.name) && "(Ljava/lang/Class;)Ljava/lang/Object;".equals(method.desc)) {
                original = method;
                break;
            }
        }
        if (original == null || original.name.startsWith("puzzle$original$")) {
            return bytes;
        }
        original.name = "puzzle$original$load";
        MethodNode replacement = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "load",
                "(Ljava/lang/Class;)Ljava/lang/Object;", null, null);
        replacement.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        replacement.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "dev/puzzle/compat/CatnipBridge", "load",
                "(Ljava/lang/Class;)Ljava/lang/Object;", false));
        replacement.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, "java/lang/Object"));
        replacement.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(replacement);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Catnip services use fallback loader");
        return writer.toByteArray();
    }
}

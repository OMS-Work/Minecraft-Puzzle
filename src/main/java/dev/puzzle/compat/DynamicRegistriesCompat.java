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

/** Tolerates duplicate Fabric dynamic-registry registrations instead of throwing. */
public final class DynamicRegistriesCompat {

    private static final String TARGET = "net.fabricmc.fabric.impl.registry.sync.DynamicRegistriesImpl";

    private DynamicRegistriesCompat() {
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
            if ("register".equals(method.name) && method.access == (Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC)) {
                original = method;
                break;
            }
        }
        if (original == null || original.name.startsWith("puzzle$original$")) {
            return bytes;
        }
        String descriptor = original.desc;
        original.name = "puzzle$original$register";
        MethodNode replacement = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "register", descriptor,
                null, null);
        replacement.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        replacement.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        replacement.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "dev/puzzle/compat/DynamicRegistriesBridge", "register",
                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false));
        replacement.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST,
                "net/minecraft/resources/RegistryDataLoader$RegistryData"));
        replacement.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(replacement);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: duplicate dynamic registries tolerated");
        return writer.toByteArray();
    }
}

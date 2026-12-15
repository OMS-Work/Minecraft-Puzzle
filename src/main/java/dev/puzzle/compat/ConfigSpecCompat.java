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
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Adds a missing config accessor to bundled (older) NeoForge config specs. */
public final class ConfigSpecCompat {

    private ConfigSpecCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.neoforged.neoforge.common.ModConfigSpec".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"net.neoforged.neoforge.common.ModConfigSpec".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("getValues".equals(method.name)
                    && "()Lcom/electronwill/nightconfig/core/UnmodifiableConfig;".equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(org.objectweb.asm.Opcodes.ACC_PUBLIC, "getValues",
                "()Lcom/electronwill/nightconfig/core/UnmodifiableConfig;", null, null);
        method.instructions.add(new MethodInsnNode(org.objectweb.asm.Opcodes.INVOKESTATIC,
                "com/electronwill/nightconfig/core/Config", "inMemory",
                "()Lcom/electronwill/nightconfig/core/Config;", false));
        method.instructions.add(new InsnNode(org.objectweb.asm.Opcodes.ARETURN));
        method.maxStack = 1;
        method.maxLocals = 1;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: added ModConfigSpec.getValues");
        return writer.toByteArray();
    }
}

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

/** NeoForge adds {@code Minecraft#getLocale()}; some UI mods call it. */
public final class MinecraftLocaleCompat {

    private static final String TARGET = "net/minecraft/client/Minecraft";

    private MinecraftLocaleCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("getLocale".equals(method.name) && "()Ljava/util/Locale;".equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "getLocale", "()Ljava/util/Locale;", null, null);
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/util/Locale", "getDefault",
                "()Ljava/util/Locale;", false));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Minecraft.getLocale");
        return writer.toByteArray();
    }
}

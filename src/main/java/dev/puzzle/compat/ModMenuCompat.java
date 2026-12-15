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
import org.objectweb.asm.tree.MethodNode;

/** Adds the ModMenu config-screen factory method malilib expects when ModMenu is absent. */
public final class ModMenuCompat {

    private static final String TARGET = "fi.dy.masa.malilib.compat.modmenu.ModMenuImpl";

    private ModMenuCompat() {
    }

    public static boolean appliesTo(String name) {
        String d = name.replace('/', '.');
        return TARGET.equals(d) || d.startsWith("fi.dy.masa.");
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        if (!TARGET.equals(dotted) && !dotted.startsWith("fi.dy.masa.")) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("getModConfigScreenFactory".equals(method.name)
                    && "()Lnet/neoforged/neoforge/client/gui/IConfigScreenFactory;".equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "getModConfigScreenFactory",
                "()Lnet/neoforged/neoforge/client/gui/IConfigScreenFactory;", null, null);
        method.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 1;
        method.maxLocals = 1;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: ModMenu factory method provided");
        return writer.toByteArray();
    }
}

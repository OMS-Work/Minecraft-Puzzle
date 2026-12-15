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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Compatibility patch for Fabric-launcher oriented mixins (e.g. owo-lib): they inject at an
 * {@code INVOKE startServer(File, Object)} inside {@code net.minecraft.server.Main.main} which the
 * direct launch path never emits. Inserting a no-op call site keeps those mixins applicable.
 */
public final class ServerMainCompat {

    private ServerMainCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.server.Main".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"net.minecraft.server.Main".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"main".equals(method.name) || !"([Ljava/lang/String;)V".equals(method.desc)) {
                continue;
            }
            InsnList bridge = new InsnList();
            bridge.add(new InsnNode(Opcodes.ACONST_NULL));
            bridge.add(new InsnNode(Opcodes.ACONST_NULL));
            bridge.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/puzzle/compat/ServerMainBridge", "startServer",
                    "(Ljava/io/File;Ljava/lang/Object;)V", false));
            method.instructions.insert(bridge);
            method.maxStack = Math.max(2, method.maxStack + 2);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: inserted startServer call site in net.minecraft.server.Main");
        return writer.toByteArray();
    }
}

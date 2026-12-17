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
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Installs mod client reload listeners into the first ReloadableResourceManager that is created. */
public final class ReloadManagerCompat {
    private static final String TARGET = "net/minecraft/server/packs/resources/ReloadableResourceManager";

    private ReloadManagerCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int patched = 0;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name)) {
                continue;
            }
            // At the end of the constructor: field initialisers (including the listener list) have run by
            // then, so listeners registered through attach() are not lost when the constructor replaces
            // the list after super().
            var insns = method.instructions;
            var cursor = insns.getFirst();
            while (cursor != null) {
                if (cursor.getOpcode() == Opcodes.RETURN) {
                    InsnList hook = new InsnList();
                    hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "net/neoforged/neoforge/client/event/ClientReloadListeners", "attach",
                            "(Lnet/minecraft/server/packs/resources/ReloadableResourceManager;)V", false));
                    insns.insertBefore(cursor, hook);
                    patched++;
                    break;
                }
                cursor = cursor.getNext();
            }
        }
        if (patched == 0) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: reload manager hook installed");
        return writer.toByteArray();
    }
}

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

/**
 * Runs mod client entrypoints (and FMLClientSetupEvent) from inside {@code Minecraft.<init>},
 * right before {@code EntityRenderers.createEntityRenderers()} snapshots the renderer providers.
 * Dispatching later leaves every renderer a mod registered at client setup missing.
 */
public final class MinecraftCtorCompat {
    private static final String TARGET = "net/minecraft/client/renderer/entity/EntityRenderers";

    private MinecraftCtorCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int patched = 0;
        for (MethodNode method : node.methods) {
            if (!"<clinit>".equals(method.name)) {
                continue;
            }
            AbstractInsnNode last = method.instructions.getLast();
            while (last != null && last.getOpcode() != Opcodes.RETURN) {
                last = last.getPrevious();
            }
            if (last != null) {
                InsnList hook = new InsnList();
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/ClientInit",
                        "run", "()V", false));
                method.instructions.insertBefore(last, hook);
                patched++;
            }
        }
        if (patched == 0) {
            System.out.println("[Puzzle] client init hook: EntityRenderers.<clinit> not found");
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String type1, String type2) {
                return "java/lang/Object";
            }
        };
        node.accept(writer);
        System.out.println("[Puzzle] client init hook installed in EntityRenderers.<clinit>");
        return writer.toByteArray();
    }
}

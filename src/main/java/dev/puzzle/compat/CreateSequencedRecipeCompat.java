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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Allows a Create sequenced fluid-only step to acquire its transitional item ingredient. */
public final class CreateSequencedRecipeCompat {

    private static final String TARGET =
            "com.simibubi.create.content.processing.sequenced.SequencedRecipe";
    private static final String NON_NULL_LIST = "net/minecraft/core/NonNullList";
    private static final String BRIDGE = "dev/puzzle/bridge/NonNullListBridge";

    private CreateSequencedRecipeCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"initFromSequencedAssembly".equals(method.name)) {
                continue;
            }
            for (AbstractInsnNode instruction : method.instructions) {
                if (!(instruction instanceof MethodInsnNode call)
                        || call.getOpcode() != Opcodes.INVOKEVIRTUAL
                        || !NON_NULL_LIST.equals(call.owner)
                        || !"set".equals(call.name)
                        || !"(ILjava/lang/Object;)Ljava/lang/Object;".equals(call.desc)) {
                    continue;
                }
                method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "setOrAdd",
                        "(L" + NON_NULL_LIST + ";ILjava/lang/Object;)Ljava/lang/Object;", false));
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
}

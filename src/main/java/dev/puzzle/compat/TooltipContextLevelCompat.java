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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Adds NeoForge {@code getLevel()} to the level-backed TooltipContext implementation. */
public final class TooltipContextLevelCompat {

    private static final String TARGET = "net/minecraft/world/item/Item$TooltipContext$2";

    private TooltipContextLevelCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("getLevel".equals(method.name)) {
                return bytes;
            }
        }
        String field = null;
        for (var f : node.fields) {
            if ("Lnet/minecraft/world/level/Level;".equals(f.desc)) {
                field = f.name;
                break;
            }
        }
        if (field == null) {
            return bytes;
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "getLevel",
                "()Lnet/minecraft/world/level/Level;", null, null);
        InsnList code = new InsnList();
        code.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, field, "Lnet/minecraft/world/level/Level;"));
        code.add(new InsnNode(Opcodes.ARETURN));
        method.instructions = code;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] tooltip context: getLevel on " + field);
        return writer.toByteArray();
    }
}

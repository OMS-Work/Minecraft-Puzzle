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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Veil 4.0.0's skinned meshes use {@code uniform uint BoneCount * gl_InstanceID}. GLSL 150/330
 * rejects uint*int (newer NeoForge drivers accept the implicit conversion), so older OpenGL 4.x
 * drivers fail to compile {@code veil:necromancer/skinned_mesh}. Intercept
 * {@code GlStateManager.glShaderSource} and cast {@code gl_InstanceID} to uint only when the
 * source declares the matching uniform as uint.
 */
public final class GlShaderSourceCompat {

    private static final String OWNER = "com/mojang/blaze3d/platform/GlStateManager";
    private static final String HELPER = "dev/puzzle/compat/GlShaderSourceFix";

    private GlShaderSourceCompat() {
    }

    public static boolean appliesTo(String name) {
        return OWNER.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"glShaderSource".equals(method.name) || !"(ILjava/util/List;)V".equals(method.desc)) {
                continue;
            }
            InsnList insns = new InsnList();
            insns.add(new VarInsnNode(Opcodes.ILOAD, 0));
            insns.add(new VarInsnNode(Opcodes.ALOAD, 1));
            insns.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "fix",
                    "(ILjava/util/List;)Ljava/util/List;", false));
            insns.add(new VarInsnNode(Opcodes.ASTORE, 1));
            method.instructions.insert(insns);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}
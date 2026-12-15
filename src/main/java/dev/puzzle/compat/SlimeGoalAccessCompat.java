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

/** NeoForge widens {@code Slime.SlimeFloatGoal}/{@code SlimeMoveControl}; Aether subclasses them. */
public final class SlimeGoalAccessCompat {

    private static final String SLIME = "net/minecraft/world/entity/monster/Slime$";

    private SlimeGoalAccessCompat() {
    }

    public static boolean appliesTo(String name) {
        return name.replace('/', '.').startsWith(SLIME.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, 0);
        org.objectweb.asm.ClassVisitor visitor = new org.objectweb.asm.ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visit(int version, int access, String internalName, String signature,
                              String superName, String[] interfaces) {
                int updated = (access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
                super.visit(version, updated, internalName, signature, superName, interfaces);
            }
        };
        reader.accept(visitor, 0);
        return writer.toByteArray();
    }
}

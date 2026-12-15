/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Vanilla keeps {@code Blocks.never(...)} and {@code BlockBehaviour.never(...)} private, while
 * NeoForge widens every overload. Mods compiled against NeoForge call the boolean three argument
 * form directly, which fails with {@code IllegalAccessError} when only the AT provided overloads
 * are widened.
 */
public final class BlockNeverAccessCompat {

    private static final String BLOCKS = "net/minecraft/world/level/block/Blocks";
    private static final String BLOCK_BEHAVIOUR = "net/minecraft/world/level/block/state/BlockBehaviour";

    private BlockNeverAccessCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        return BLOCKS.replace('/', '.').equals(dotted) || BLOCK_BEHAVIOUR.replace('/', '.').equals(dotted);
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, 0);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String method, String descriptor, String signature,
                                             String[] exceptions) {
                int updated = access;
                if (("never".equals(method) || "leaves".equals(method))
                        && (updated & (Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) != 0) {
                    updated = (updated & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
                }
                return super.visitMethod(updated, method, descriptor, signature, exceptions);
            }
        };
        reader.accept(visitor, 0);
        return writer.toByteArray();
    }
}

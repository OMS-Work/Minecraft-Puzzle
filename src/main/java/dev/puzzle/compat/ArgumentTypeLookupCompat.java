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
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Routes ArgumentTypeInfos.byClass misses through the registry scan in the shim. */
public final class ArgumentTypeLookupCompat {

    public static boolean appliesTo(String name) {
        return "net.minecraft.commands.synchronization.ArgumentTypeInfos".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String className, byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String type1, String type2) {
                return "java/lang/Object";
            }
        };
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor inner = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!"byClass".equals(name)) {
                    return inner;
                }
                return new MethodVisitor(Opcodes.ASM9, inner) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                "net/neoforged/neoforge/commands/PuzzleArgumentTypes",
                                "lookup",
                                "(Lcom/mojang/brigadier/arguments/ArgumentType;)Lnet/minecraft/commands/synchronization/ArgumentTypeInfo;",
                                false);
                        super.visitInsn(Opcodes.DUP);
                        Label skip = new Label();
                        super.visitJumpInsn(Opcodes.IFNULL, skip);
                        super.visitInsn(Opcodes.ARETURN);
                        super.visitLabel(skip);
                        super.visitInsn(Opcodes.POP);
                    }
                };
            }
        }, ClassReader.SKIP_FRAMES);
        return writer.toByteArray();
    }
}

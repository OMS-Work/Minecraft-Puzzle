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
 * Fires the Fabric command registration callbacks once {@code Commands.<init>} has populated its
 * dispatcher. Without this, Fabric mods that register brigadier commands never see a hook.
 */
public final class CommandRegistrationCompat {

    private static final java.util.concurrent.atomic.AtomicBoolean INJECTED =
            new java.util.concurrent.atomic.AtomicBoolean();

    private static final java.util.concurrent.atomic.AtomicBoolean injected = INJECTED;

    private CommandRegistrationCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.server.players.PlayerList".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
            @Override
            protected String getCommonSuperClass(String left, String right) {
                return "java/lang/Object";
            }
        };
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String method, String descriptor,
                    String signature, String[] exceptions) {
                MethodVisitor inner = super.visitMethod(access, method, descriptor, signature, exceptions);
                if (!"placeNewPlayer".equals(method)) {
                    return inner;
                }
                return new MethodVisitor(Opcodes.ASM9, inner) {
                    @Override
                    public void visitInsn(int opcode) {
                        if (opcode == Opcodes.RETURN && injected.compareAndSet(false, true)) {
                            super.visitVarInsn(Opcodes.ALOAD, 0);
                            super.visitFieldInsn(Opcodes.GETFIELD, "net/minecraft/server/players/PlayerList",
                                    "server", "Lnet/minecraft/server/MinecraftServer;");
                            super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                    "net/fabricmc/fabric/api/command/v2/CommandRegistrationCallback",
                                    "fireFromServer", "(Lnet/minecraft/server/MinecraftServer;)V", true);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        }, 0);
        byte[] output = writer.toByteArray();
        if (output.length == input.length) {
            return input;
        }
        System.out.println("[Puzzle] command registration hook installed (player join): " + output.length + " bytes");
        return output;
    }
}

/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package dev.puzzle.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Fires the Fabric command registration callbacks once {@code Commands.<init>} has populated its dispatcher. Without this, Fabric mods that register brigadier commands never see a hook. */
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

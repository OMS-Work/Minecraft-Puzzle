/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package dev.puzzle.compat;

import java.util.List;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.MethodNode;

/** Debug aid: wraps {@code PacketDecoder#decode} in a catch-all that prints the failure cause before rethrowing. */
public final class PacketDecodeDebugCompat {
    public static boolean appliesTo(String name) {
        boolean hit = Boolean.getBoolean("puzzle.debug.packet")
                && "net/minecraft/network/PacketDecoder".equals(name);
        if (hit) {
            System.err.println("[Puzzle] packet decoder debug: patching " + name);
        }
        return hit;
    }

    public static byte[] patch(String name, byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return "java/lang/Object";
            }
        };
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor delegate = super.visitMethod(access, methodName, descriptor, signature, exceptions);
                if (!"decode".equals(methodName)) {
                    return delegate;
                }
                MethodNode node = new MethodNode(Opcodes.ASM9, access, methodName, descriptor, signature, exceptions) {
                    @Override
                    public void visitEnd() {
                        if (instructions.size() > 0) {
                            Label start = new Label();
                            Label end = new Label();
                            Label handler = new Label();
                            instructions.insert(new org.objectweb.asm.tree.LabelNode(start));
                            instructions.add(new org.objectweb.asm.tree.LabelNode(end));
                            instructions.add(new org.objectweb.asm.tree.LabelNode(handler));
                            instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ASTORE, 10));
                            instructions.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETSTATIC,
                                    "java/lang/System", "err", "Ljava/io/PrintStream;"));
                            instructions.add(new org.objectweb.asm.tree.LdcInsnNode("[Puzzle] packet decode failed: "));
                            instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                                    "java/io/PrintStream", "print", "(Ljava/lang/String;)V", false));
                            instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 10));
                            instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                                    "java/lang/Throwable", "getCause", "()Ljava/lang/Throwable;", false));
                            instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                                    "java/io/PrintStream", "println", "(Ljava/lang/Object;)V", false));
                            instructions.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 10));
                            instructions.add(new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                                    "java/lang/Throwable", "getCause", "()Ljava/lang/Throwable;", false));
                            instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ATHROW));
                            tryCatchBlocks.add(new org.objectweb.asm.tree.TryCatchBlockNode(
                                    new org.objectweb.asm.tree.LabelNode(start),
                                    new org.objectweb.asm.tree.LabelNode(end),
                                    new org.objectweb.asm.tree.LabelNode(handler),
                                    "java/lang/Throwable"));
                        }
                        accept(delegate);
                    }
                };
                return node;
            }
        };
        reader.accept(visitor, ClassReader.EXPAND_FRAMES);
        return writer.toByteArray();
    }
}

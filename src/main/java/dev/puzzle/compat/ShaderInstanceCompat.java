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

/** NeoForge adds a {@code ShaderInstance(ResourceProvider, ResourceLocation, VertexFormat)} constructor which NeoForge-only mods (ModernUI, ...) link against, and it resolves shader resources from the… */
public final class ShaderInstanceCompat {

    private static final String OWNER = "net/minecraft/client/renderer/ShaderInstance";
    private static final String RESOLVER = "$puzzle$resolveShaderLocation";
    private static final String RL = "net/minecraft/resources/ResourceLocation";

    private ShaderInstanceCompat() {
    }

    public static boolean appliesTo(String name) {
        return OWNER.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String method, String descriptor, String signature,
                                             String[] exceptions) {
                MethodVisitor inner = super.visitMethod(access, method, descriptor, signature, exceptions);
                return new MethodVisitor(Opcodes.ASM9, inner) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String m, String desc, boolean itf) {
                        if (opcode == Opcodes.INVOKESTATIC && owner.equals(RL)
                                && m.equals("withDefaultNamespace")
                                && desc.equals("(Ljava/lang/String;)L" + RL + ";")) {
                            super.visitMethodInsn(Opcodes.INVOKESTATIC, OWNER, RESOLVER,
                                    "(Ljava/lang/String;)L" + RL + ";", false);
                        } else {
                            super.visitMethodInsn(opcode, owner, m, desc, itf);
                        }
                    }
                };
            }

            @Override
            public void visitEnd() {
                addConstructor();
                addResolver();
                cv.visitEnd();
            }

            private void addConstructor() {
                MethodVisitor mv = cv.visitMethod(Opcodes.ACC_PUBLIC, "<init>",
                        "(Lnet/minecraft/server/packs/resources/ResourceProvider;"
                                + "L" + RL + ";Lcom/mojang/blaze3d/vertex/VertexFormat;)V", null, null);
                mv.visitCode();
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitVarInsn(Opcodes.ALOAD, 1);
                mv.visitVarInsn(Opcodes.ALOAD, 2);
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, RL, "getNamespace", "()Ljava/lang/String;", false);
                mv.visitLdcInsn(":");
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "concat",
                        "(Ljava/lang/String;)Ljava/lang/String;", false);
                mv.visitVarInsn(Opcodes.ALOAD, 2);
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, RL, "getPath", "()Ljava/lang/String;", false);
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "concat",
                        "(Ljava/lang/String;)Ljava/lang/String;", false);
                mv.visitVarInsn(Opcodes.ALOAD, 3);
                mv.visitMethodInsn(Opcodes.INVOKESPECIAL, OWNER, "<init>",
                        "(Lnet/minecraft/server/packs/resources/ResourceProvider;Ljava/lang/String;"
                                + "Lcom/mojang/blaze3d/vertex/VertexFormat;)V", false);
                mv.visitInsn(Opcodes.RETURN);
                mv.visitMaxs(0, 0);
                mv.visitEnd();
            }

            private void addResolver() {
                MethodVisitor mv = cv.visitMethod(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, RESOLVER,
                        "(Ljava/lang/String;)L" + RL + ";", null, null);
                mv.visitCode();
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitIntInsn(Opcodes.BIPUSH, ':');
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "indexOf", "(I)I", false);
                mv.visitVarInsn(Opcodes.ISTORE, 1);
                mv.visitVarInsn(Opcodes.ILOAD, 1);
                org.objectweb.asm.Label namespaced = new org.objectweb.asm.Label();
                mv.visitJumpInsn(Opcodes.IFGE, namespaced);
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitMethodInsn(Opcodes.INVOKESTATIC, RL, "withDefaultNamespace",
                        "(Ljava/lang/String;)L" + RL + ";", false);
                mv.visitInsn(Opcodes.ARETURN);
                mv.visitLabel(namespaced);
                mv.visitFrame(Opcodes.F_FULL, 2, new Object[] {"java/lang/String", Opcodes.INTEGER}, 0, new Object[0]);
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitIntInsn(Opcodes.BIPUSH, '/');
                mv.visitVarInsn(Opcodes.ILOAD, 1);
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "lastIndexOf", "(II)I", false);
                mv.visitVarInsn(Opcodes.ISTORE, 2);
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitVarInsn(Opcodes.ILOAD, 2);
                mv.visitInsn(Opcodes.ICONST_1);
                mv.visitInsn(Opcodes.IADD);
                mv.visitVarInsn(Opcodes.ILOAD, 1);
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "substring", "(II)Ljava/lang/String;", false);
                mv.visitVarInsn(Opcodes.ASTORE, 3);
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitInsn(Opcodes.ICONST_0);
                mv.visitVarInsn(Opcodes.ILOAD, 2);
                mv.visitInsn(Opcodes.ICONST_1);
                mv.visitInsn(Opcodes.IADD);
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "substring", "(II)Ljava/lang/String;", false);
                mv.visitVarInsn(Opcodes.ASTORE, 4);
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitVarInsn(Opcodes.ILOAD, 1);
                mv.visitInsn(Opcodes.ICONST_1);
                mv.visitInsn(Opcodes.IADD);
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "substring", "(I)Ljava/lang/String;", false);
                mv.visitVarInsn(Opcodes.ASTORE, 5);
                mv.visitTypeInsn(Opcodes.NEW, RL);
                mv.visitInsn(Opcodes.DUP);
                mv.visitVarInsn(Opcodes.ALOAD, 3);
                mv.visitVarInsn(Opcodes.ALOAD, 4);
                mv.visitVarInsn(Opcodes.ALOAD, 5);
                mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/String", "concat",
                        "(Ljava/lang/String;)Ljava/lang/String;", false);
                mv.visitMethodInsn(Opcodes.INVOKESPECIAL, RL, "<init>", "(Ljava/lang/String;Ljava/lang/String;)V", false);
                mv.visitInsn(Opcodes.ARETURN);
                mv.visitMaxs(0, 0);
                mv.visitEnd();
            }
        }, 0);
        return writer.toByteArray();
    }
}

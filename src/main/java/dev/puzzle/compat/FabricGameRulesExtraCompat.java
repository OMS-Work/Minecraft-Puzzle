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
import org.objectweb.asm.Type;

/** Remaining Fabric game rule mixin replacements: the boolean rule factory accessor and the integer rule value accessors. Both ship as placeholder bodies/absent members because the mixins never ran. */
public final class FabricGameRulesExtraCompat {

    private static final String BOOLEAN_ACCESSOR = "net.fabricmc.fabric.mixin.gamerule.GameRulesBooleanRuleAccessor";
    private static final String INTEGER_VALUE = "net.minecraft.world.level.GameRules$IntegerValue";
    private static final String INT_ACCESSOR = "net/fabricmc/fabric/mixin/gamerule/GameRulesIntRuleAccessor";
    private static final String BRIDGE = "dev/puzzle/compat/GameRulesBridge";

    private FabricGameRulesExtraCompat() {
    }

    public static boolean appliesTo(String name) {
        String dotted = name.replace('/', '.');
        if (BOOLEAN_ACCESSOR.equals(dotted)) {
            return true;
        }
        return INTEGER_VALUE.equals(dotted) && fabricApiPresent();
    }

    private static boolean fabricApiPresent() {
        try {
            ClassLoader loader = Thread.currentThread().getContextClassLoader();
            Class.forName(INT_ACCESSOR.replace('/', '.'), false, loader);
            return true;
        } catch (Throwable missing) {
            return false;
        }
    }

    public static byte[] patch(String name, byte[] bytes) {
        String dotted = name.replace('/', '.');
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        if (INTEGER_VALUE.equals(dotted)) {
            reader.accept(integerValue(writer), 0);
        } else {
            reader.accept(booleanAccessor(writer), 0);
        }
        return writer.toByteArray();
    }

    private static ClassVisitor booleanAccessor(ClassWriter writer) {
        return new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String method, String descriptor, String signature,
                                             String[] exceptions) {
                MethodVisitor next = super.visitMethod(access, method, descriptor, signature, exceptions);
                if (!"invokeCreate".equals(method)) {
                    return next;
                }
                String returnType = Type.getReturnType(descriptor).getInternalName();
                return new MethodVisitor(Opcodes.ASM9, next) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        super.visitVarInsn(Opcodes.ILOAD, 0);
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "booleanCreate",
                                "(ZLjava/lang/Object;)Ljava/lang/Object;", false);
                        super.visitTypeInsn(Opcodes.CHECKCAST, returnType);
                        super.visitInsn(Opcodes.ARETURN);
                    }

                    @Override
                    public void visitVarInsn(int opcode, int varIndex) {
                    }

                    @Override
                    public void visitTypeInsn(int opcode, String type) {
                    }

                    @Override
                    public void visitLdcInsn(Object value) {
                    }

                    @Override
                    public void visitMethodInsn(int opcode, String owner, String methodName,
                                                String methodDescriptor, boolean isInterface) {
                    }

                    @Override
                    public void visitInsn(int opcode) {
                    }

                    @Override
                    public void visitIntInsn(int opcode, int operand) {
                    }

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDescriptor) {
                    }

                    @Override
                    public void visitMaxs(int maxStack, int maxLocals) {
                        super.visitMaxs(3, 2);
                    }
                };
            }
        };
    }

    private static ClassVisitor integerValue(ClassWriter writer) {
        return new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visit(int version, int access, String internalName, String signature, String superName,
                              String[] interfaces) {
                boolean present = false;
                for (String existing : interfaces) {
                    if (INT_ACCESSOR.equals(existing)) {
                        present = true;
                        break;
                    }
                }
                if (present) {
                    super.visit(version, access, internalName, signature, superName, interfaces);
                    return;
                }
                String[] merged = new String[interfaces.length + 1];
                System.arraycopy(interfaces, 0, merged, 0, interfaces.length);
                merged[interfaces.length] = INT_ACCESSOR;
                super.visit(version, access, internalName, signature, superName, merged);
            }

            private boolean hasGetValue;
            private boolean hasSetValue;

            @Override
            public MethodVisitor visitMethod(int access, String method, String descriptor, String signature,
                                             String[] exceptions) {
                if ("getValue".equals(method) && "()I".equals(descriptor)) {
                    hasGetValue = true;
                } else if ("setValue".equals(method) && "(I)V".equals(descriptor)) {
                    hasSetValue = true;
                }
                return super.visitMethod(access, method, descriptor, signature, exceptions);
            }

            @Override
            public void visitEnd() {
                if (hasGetValue && hasSetValue) {
                    super.visitEnd();
                    return;
                }
                if (!hasGetValue) {
                MethodVisitor getter = super.visitMethod(Opcodes.ACC_PUBLIC, "getValue", "()I", null, null);
                getter.visitCode();
                getter.visitVarInsn(Opcodes.ALOAD, 0);
                getter.visitFieldInsn(Opcodes.GETFIELD, INTEGER_VALUE.replace('.', '/'), "value", "I");
                getter.visitInsn(Opcodes.IRETURN);
                getter.visitMaxs(0, 0);
                getter.visitEnd();
                }
                if (!hasSetValue) {
                MethodVisitor setter = super.visitMethod(Opcodes.ACC_PUBLIC, "setValue", "(I)V", null, null);
                setter.visitCode();
                setter.visitVarInsn(Opcodes.ALOAD, 0);
                setter.visitVarInsn(Opcodes.ILOAD, 1);
                setter.visitFieldInsn(Opcodes.PUTFIELD, INTEGER_VALUE.replace('.', '/'), "value", "I");
                setter.visitInsn(Opcodes.RETURN);
                setter.visitMaxs(0, 0);
                setter.visitEnd();
                }
                super.visitEnd();
            }
        };
    }
}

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

/** Fabric API's game rule module injects {@code RuleKeyExtensions} into the vanilla rule key through a mixin. */
public final class FabricGameRuleKeyCompat {

    private static final String TARGET = "net.minecraft.world.level.GameRules$Key";
    private static final String EXTENSIONS = "net/fabricmc/fabric/impl/gamerule/RuleKeyExtensions";
    private static final String CATEGORY = "Lnet/fabricmc/fabric/api/gamerule/v1/CustomGameRuleCategory;";
    private static final String FIELD = "puzzle$customCategory";

    private FabricGameRuleKeyCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.')) && fabricApiPresent();
    }

    /** The interface only exists when Fabric API's game rule module is on the classpath. */
    private static boolean fabricApiPresent() {
        try {
            ClassLoader loader = Thread.currentThread().getContextClassLoader();
            Class.forName(EXTENSIONS.replace('/', '.'), false, loader);
            return true;
        } catch (Throwable missing) {
            return false;
        }
    }

    public static byte[] patch(String name, byte[] bytes) {
        boolean[] present = new boolean[4];
        new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(int version, int access, String internalName, String signature, String superName,
                              String[] interfaces) {
                for (String itf : interfaces) {
                    if (EXTENSIONS.equals(itf)) {
                        present[0] = true;
                        break;
                    }
                }
            }

            @Override
            public org.objectweb.asm.FieldVisitor visitField(int access, String fieldName, String descriptor,
                                                            String signature, Object value) {
                if (FIELD.equals(fieldName)) {
                    present[1] = true;
                }
                return null;
            }

            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor, String signature,
                                             String[] exceptions) {
                if ("fabric_getCustomCategory".equals(methodName)) {
                    present[2] = true;
                }
                if ("fabric_setCustomCategory".equals(methodName)) {
                    present[3] = true;
                }
                return null;
            }
        }, ClassReader.SKIP_CODE);

        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visit(int version, int access, String internalName, String signature, String superName,
                              String[] interfaces) {
                if (present[0]) {
                    super.visit(version, access, internalName, signature, superName, interfaces);
                    return;
                }
                String[] merged = new String[interfaces.length + 1];
                System.arraycopy(interfaces, 0, merged, 0, interfaces.length);
                merged[interfaces.length] = EXTENSIONS;
                super.visit(version, access, internalName, signature, superName, merged);
            }

            @Override
            public void visitEnd() {
                if (!present[1]) {
                    super.visitField(Opcodes.ACC_PRIVATE, FIELD, CATEGORY, null, null).visitEnd();
                }

                if (!present[2]) {
                    MethodVisitor getter = super.visitMethod(Opcodes.ACC_PUBLIC, "fabric_getCustomCategory",
                            "()" + CATEGORY, null, null);
                    getter.visitCode();
                    getter.visitVarInsn(Opcodes.ALOAD, 0);
                    getter.visitFieldInsn(Opcodes.GETFIELD, TARGET.replace('.', '/'), FIELD, CATEGORY);
                    getter.visitInsn(Opcodes.ARETURN);
                    getter.visitMaxs(0, 0);
                    getter.visitEnd();
                }

                if (!present[3]) {
                    MethodVisitor setter = super.visitMethod(Opcodes.ACC_PUBLIC, "fabric_setCustomCategory",
                            "(" + CATEGORY + ")V", null, null);
                    setter.visitCode();
                    setter.visitVarInsn(Opcodes.ALOAD, 0);
                    setter.visitVarInsn(Opcodes.ALOAD, 1);
                    setter.visitFieldInsn(Opcodes.PUTFIELD, TARGET.replace('.', '/'), FIELD, CATEGORY);
                    setter.visitInsn(Opcodes.RETURN);
                    setter.visitMaxs(0, 0);
                    setter.visitEnd();
                }

                super.visitEnd();
            }
        };
        reader.accept(visitor, 0);
        return writer.toByteArray();
    }
}

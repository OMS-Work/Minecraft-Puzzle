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

/** Adds NeoForge's supplier-based food effect overload to vanilla's builder. */
public final class FoodPropertiesCompat {

    private static final String TARGET = "net.minecraft.world.food.FoodProperties$Builder";
    private static final String EFFECT = "effect";
    private static final String DESC =
            "(Ljava/util/function/Supplier;F)Lnet/minecraft/world/food/FoodProperties$Builder;";

    private FoodPropertiesCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            private boolean present;

            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                    String signature, String[] exceptions) {
                if (EFFECT.equals(methodName) && DESC.equals(descriptor)) {
                    present = true;
                }
                return super.visitMethod(access, methodName, descriptor, signature, exceptions);
            }

            @Override
            public void visitEnd() {
                if (!present) {
                    MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, EFFECT, DESC, null, null);
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitVarInsn(Opcodes.ALOAD, 1);
                    method.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Supplier", "get",
                            "()Ljava/lang/Object;", true);
                    method.visitTypeInsn(Opcodes.CHECKCAST, "net/minecraft/world/effect/MobEffectInstance");
                    method.visitVarInsn(Opcodes.FLOAD, 2);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, TARGET, EFFECT,
                            "(Lnet/minecraft/world/effect/MobEffectInstance;F)Lnet/minecraft/world/food/FoodProperties$Builder;",
                            false);
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                }
                super.visitEnd();
            }
        };
        reader.accept(visitor, 0);
        return writer.toByteArray();
    }
}

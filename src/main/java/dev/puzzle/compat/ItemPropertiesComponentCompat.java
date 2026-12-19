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

/** NeoForge adds {@code Item.Properties#component(Supplier<DataComponentType<T>>, T)} on top of the vanilla reference-type overload. Mods compiled against NeoForge call it directly. */
public final class ItemPropertiesComponentCompat {

    private static final String TARGET = "net.minecraft.world.item.Item$Properties";
    private static final String INTERNAL = "net/minecraft/world/item/Item$Properties";
    private static final String SUPPLIER = "java/util/function/Supplier";
    private static final String TYPE = "net/minecraft/core/component/DataComponentType";
    private static final String DESC = "(L" + SUPPLIER + ";Ljava/lang/Object;)L" + INTERNAL + ";";

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] transform(String name, byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        boolean[] present = {false};
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                if ("component".equals(methodName) && DESC.equals(descriptor)) {
                    present[0] = true;
                }
                return super.visitMethod(access, methodName, descriptor, signature, exceptions);
            }

            @Override
            public void visitEnd() {
                if (!present[0]) {
                    MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "component", DESC,
                            "<T:Ljava/lang/Object;>(Ljava/util/function/Supplier<+L" + TYPE + "<TT;>;TT;)L"
                                    + INTERNAL + ";", null);
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitVarInsn(Opcodes.ALOAD, 1);
                    method.visitMethodInsn(Opcodes.INVOKEINTERFACE, SUPPLIER, "get",
                            "()Ljava/lang/Object;", true);
                    method.visitTypeInsn(Opcodes.CHECKCAST, TYPE);
                    method.visitVarInsn(Opcodes.ALOAD, 2);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, INTERNAL, "component",
                            "(L" + TYPE + ";Ljava/lang/Object;)L" + INTERNAL + ";", false);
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

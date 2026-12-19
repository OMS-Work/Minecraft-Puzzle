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

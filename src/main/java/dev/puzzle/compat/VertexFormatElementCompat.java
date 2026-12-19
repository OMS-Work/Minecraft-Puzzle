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
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** NeoForge adds {@code VertexFormatElement.findNextId()} (used by Create Big Cannons and Lodestone to allocate ids for custom vertex elements). */
public final class VertexFormatElementCompat {

    private static final String TARGET = "com.mojang.blaze3d.vertex.VertexFormatElement";

    private VertexFormatElementCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("findNextId".equals(method.name) && "()I".equals(method.desc)) {
                return bytes;
            }
        }
        MethodVisitor method = node.visitMethod(
                Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "findNextId", "()I", null, null);
        method.visitCode();
        method.visitMethodInsn(Opcodes.INVOKESTATIC,
                "dev/puzzle/compat/VertexFormatElementCompat", "nextId", "()I", false);
        method.visitInsn(Opcodes.IRETURN);
        method.visitMaxs(1, 0);
        method.visitEnd();
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: added VertexFormatElement.findNextId()");
        return writer.toByteArray();
    }

    /** First unoccupied id in {@code VertexFormatElement.BY_ID}. */
    public static int nextId() {
        try {
            Class<?> type = Class.forName("com.mojang.blaze3d.vertex.VertexFormatElement", false,
                    VertexFormatElementCompat.class.getClassLoader());
            java.lang.reflect.Field field = type.getDeclaredField("BY_ID");
            field.setAccessible(true);
            Object[] byId = (Object[]) field.get(null);
            for (int i = 0; i < byId.length; i++) {
                if (byId[i] == null) {
                    return i;
                }
            }
            return byId.length;
        } catch (Throwable failure) {
            return 6;
        }
    }
}

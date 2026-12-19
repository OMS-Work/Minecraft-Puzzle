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

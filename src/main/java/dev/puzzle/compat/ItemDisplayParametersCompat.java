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

/** NeoForge adds {@code hasPermissions()} to the creative tab display parameters. */
public final class ItemDisplayParametersCompat {

    private static final String TARGET =
            "net/minecraft/world/item/CreativeModeTab$ItemDisplayParameters";

    private ItemDisplayParametersCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        boolean[] present = {false};
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                if ("hasPermissions".equals(methodName) && "()Z".equals(descriptor)) {
                    present[0] = true;
                }
                return super.visitMethod(access, methodName, descriptor, signature, exceptions);
            }

            @Override
            public void visitEnd() {
                if (!present[0]) {
                    MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "hasPermissions", "()Z", null, null);
                    method.visitCode();
                    method.visitInsn(Opcodes.ICONST_1);
                    method.visitInsn(Opcodes.IRETURN);
                    method.visitMaxs(1, 1);
                    method.visitEnd();
                }
                super.visitEnd();
            }
        };
        reader.accept(visitor, 0);
        return writer.toByteArray();
    }
}

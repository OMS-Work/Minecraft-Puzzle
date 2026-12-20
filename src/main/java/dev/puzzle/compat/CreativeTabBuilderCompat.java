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

/** NeoForge adds {@code CreativeModeTab.Builder.displayItems(Collection)} so mods can feed a pre-built list of stacks; vanilla only takes a generator. */
public final class CreativeTabBuilderCompat {

    private static final String TARGET = "net/minecraft/world/item/CreativeModeTab$Builder";
    private static final String DESCRIPTOR = "Lnet/minecraft/world/item/CreativeModeTab$Builder;";

    private CreativeTabBuilderCompat() {
    }

    public static boolean appliesTo(String name) {
        return name.replace('/', '.').equals(TARGET.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public void visitEnd() {
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC,
                        "displayItems", "(Ljava/util/Collection;)" + DESCRIPTOR, null, null);
                if (method != null) {
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitVarInsn(Opcodes.ALOAD, 1);
                    method.visitMethodInsn(Opcodes.INVOKESTATIC,
                            "net/neoforged/neoforge/event/CreativeTabBuilderHelpers", "displayItems",
                            "(" + DESCRIPTOR + "Ljava/util/Collection;)" + DESCRIPTOR, false);
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitMaxs(0, 0);
                    method.visitEnd();
                }
                super.visitEnd();
            }
        };
        reader.accept(visitor, ClassReader.SKIP_FRAMES);
        return writer.toByteArray();
    }
}

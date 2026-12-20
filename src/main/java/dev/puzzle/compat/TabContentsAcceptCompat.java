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

import java.util.HashSet;
import java.util.Set;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** NeoForge's {@code BuildCreativeModeTabContentsEvent} exposes overloads that take {@code CreativeModeTab.TabVisibility}. */
public final class TabContentsAcceptCompat {

    private static final String TARGET = "net/neoforged/neoforge/event/BuildCreativeModeTabContentsEvent";
    private static final String ITEM_STACK = "Lnet/minecraft/world/item/ItemStack;";
    private static final String VISIBILITY = "Lnet/minecraft/world/item/CreativeModeTab$TabVisibility;";
    private static final String SORTED_SET = "Lit/unimi/dsi/fastutil/objects/ObjectSortedSet;";

    private TabContentsAcceptCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassReader reader = new ClassReader(bytes);
        final ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        final Set<String> present = new HashSet<>();
        ClassVisitor visitor = new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String methodName, String descriptor,
                                             String signature, String[] exceptions) {
                present.add(methodName + descriptor);
                return super.visitMethod(access, methodName, descriptor, signature, exceptions);
            }

            @Override
            public void visitEnd() {
                // accept(ItemStack, TabVisibility) -> accept(ItemStack)
                delegate("accept", "(" + ITEM_STACK + VISIBILITY + ")V", "accept", "(" + ITEM_STACK + ")V", 2);

                // insertFirst(ItemStack, TabVisibility) -> insertFirst(ItemStack)
                delegate("insertFirst", "(" + ITEM_STACK + VISIBILITY + ")V", "insertFirst",
                        "(" + ITEM_STACK + ")V", 2);

                // insertBefore/insertAfter(existing, stack, visibility) -> insertRelative(a, b, z)
                insertRelative("insertBefore", false);
                insertRelative("insertAfter", true);

                // getParentEntries() -> emptySortedEntries()
                if (!present.contains("getParentEntries()" + SORTED_SET)) {
                    MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, "getParentEntries",
                            "()" + SORTED_SET, null, null);
                    method.visitCode();
                    method.visitVarInsn(Opcodes.ALOAD, 0);
                    method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, TARGET, "emptySortedEntries",
                            "()" + SORTED_SET, false);
                    method.visitInsn(Opcodes.ARETURN);
                    method.visitMaxs(1, 1);
                    method.visitEnd();
                }
                delegate("remove", "(" + ITEM_STACK + VISIBILITY + ")V", "remove", "(" + ITEM_STACK + ")V", 3);
                super.visitEnd();
            }

            /** Declares {@code name(ItemStack,TabVisibility)} forwarding to {@code target}. */
            private void delegate(String name, String desc, String target, String targetDesc, int maxStack) {
                if (present.contains(name + desc)) {
                    return;
                }
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, name, desc, null, null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, TARGET, target, targetDesc, false);
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(maxStack, 3);
                method.visitEnd();
            }

            /** Declares insertBefore/insertAfter, forwarding to {@code insertRelative}. */
            private void insertRelative(String name, boolean after) {
                String desc = "(" + ITEM_STACK + ITEM_STACK + VISIBILITY + ")V";
                if (present.contains(name + desc)) {
                    return;
                }
                MethodVisitor method = super.visitMethod(Opcodes.ACC_PUBLIC, name, desc, null, null);
                method.visitCode();
                method.visitVarInsn(Opcodes.ALOAD, 0);
                method.visitVarInsn(Opcodes.ALOAD, 1);
                method.visitVarInsn(Opcodes.ALOAD, 2);
                method.visitInsn(after ? Opcodes.ICONST_1 : Opcodes.ICONST_0);
                method.visitMethodInsn(Opcodes.INVOKEVIRTUAL, TARGET, "insertRelative",
                        "(" + ITEM_STACK + ITEM_STACK + "Z)V", false);
                method.visitInsn(Opcodes.RETURN);
                method.visitMaxs(4, 4);
                method.visitEnd();
            }
        };
        reader.accept(visitor, 0);
        return writer.toByteArray();
    }
}

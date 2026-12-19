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
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Vanilla's {@code RecipeBookCategories} enum has an {@code itemIcons} list and a {@code (ItemStack...)} constructor. */
public final class RecipeBookCategoriesCompat {
    private static final String TARGET = "net/minecraft/client/RecipeBookCategories";
    private static final String ICONS_DESC = "Ljava/util/List;";
    private static final String CTOR_DESC = "(Ljava/lang/String;ILjava/util/function/Supplier;)V";

    private RecipeBookCategoriesCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.methods.stream().anyMatch(m -> "<init>".equals(m.name) && CTOR_DESC.equals(m.desc))) {
            return bytes;
        }
        if (node.fields.stream().noneMatch(f -> "itemIcons".equals(f.name))) {
            return bytes;
        }
        MethodNode ctor = new MethodNode(Opcodes.ACC_PRIVATE, "<init>", CTOR_DESC, null, null);
        InsnList ci = ctor.instructions;
        ci.add(new VarInsnNode(Opcodes.ALOAD, 0));
        ci.add(new VarInsnNode(Opcodes.ALOAD, 1));
        ci.add(new VarInsnNode(Opcodes.ILOAD, 2));
        ci.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "java/lang/Enum", "<init>",
                "(Ljava/lang/String;I)V", false));
        ci.add(new VarInsnNode(Opcodes.ALOAD, 0));
        ci.add(new VarInsnNode(Opcodes.ALOAD, 3));
        ci.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/function/Supplier", "get",
                "()Ljava/lang/Object;", true));
        ci.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, "java/util/List"));
        ci.add(new FieldInsnNode(Opcodes.PUTFIELD, TARGET, "itemIcons", ICONS_DESC));
        ci.add(new InsnNode(Opcodes.RETURN));
        ctor.maxStack = 3;
        ctor.maxLocals = 4;
        node.methods.add(ctor);

        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(cw);
        System.out.println("[Puzzle] compat: RecipeBookCategories extension constructor added");
        return cw.toByteArray();
    }
}

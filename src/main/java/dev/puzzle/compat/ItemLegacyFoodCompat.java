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

/** Restores {@code Item.method_19263()Z} (the 1.20.1 {@code Item#isEdible} that cross-version mods still call). */
public final class ItemLegacyFoodCompat {

    private static final String ITEM = "net/minecraft/world/item/Item";
    private static final String STACK = "net/minecraft/world/item/ItemStack";
    private static final String COMPONENTS = "net/minecraft/core/component/DataComponents";
    private static final String COMPONENT_TYPE = "Lnet/minecraft/core/component/DataComponentType;";

    private ItemLegacyFoodCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.world.item.Item".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("method_19263".equals(method.name)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "method_19263", "()Z", null, null);
        InsnList code = method.instructions;
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ITEM, "getDefaultInstance",
                "()L" + STACK + ";", false));
        code.add(new FieldInsnNode(Opcodes.GETSTATIC, COMPONENTS, "FOOD", COMPONENT_TYPE));
        code.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE,
                "net/minecraft/core/component/DataComponentHolder", "has",
                "(" + COMPONENT_TYPE + ")Z", true));
        code.add(new InsnNode(Opcodes.IRETURN));
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Item.method_19263 (legacy isEdible) restored");
        return writer.toByteArray();
    }
}

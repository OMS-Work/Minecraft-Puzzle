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

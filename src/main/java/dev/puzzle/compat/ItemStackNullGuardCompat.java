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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Registrate based creative tabs sometimes hand a {@code null} {@link net.minecraft.world.level.ItemLike} to {@code new ItemStack(...)} when a row only partially replayed. */
public final class ItemStackNullGuardCompat {

    private static final String ITEM_STACK = "net/minecraft/world/item/ItemStack";
    private static final String ITEM_LIKE = "net/minecraft/world/level/ItemLike";
    private static final String ITEM = "net/minecraft/world/item/Item";
    private static final String COMPONENTS = "net/minecraft/core/component/PatchedDataComponentMap";
    private static final String COMPONENT_MAP = "net/minecraft/core/component/DataComponentMap";
    private static final String HELPER = "net/neoforged/neoforge/common/PuzzleItemStacks";

    private ItemStackNullGuardCompat() {
    }

    public static boolean appliesTo(String name) {
        return ITEM_STACK.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name) || !("(L" + ITEM_LIKE + ";I)V").equals(method.desc)) {
                continue;
            }
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            if (method.localVariables != null) {
                method.localVariables.clear();
            }
            // this(itemLike, amount, new PatchedDataComponentMap(resolve(itemLike).components()))
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "resolve",
                    "(L" + ITEM_LIKE + ";)L" + ITEM + ";", false));
            method.instructions.add(new VarInsnNode(Opcodes.ILOAD, 2));
            method.instructions.add(new TypeInsnNode(Opcodes.NEW, COMPONENTS));
            method.instructions.add(new InsnNode(Opcodes.DUP));
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "resolve",
                    "(L" + ITEM_LIKE + ";)L" + ITEM + ";", false));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ITEM, "components",
                    "()L" + COMPONENT_MAP + ";", false));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, COMPONENTS, "<init>",
                    "(L" + COMPONENT_MAP + ";)V", false));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, ITEM_STACK, "<init>",
                    "(L" + ITEM_LIKE + ";IL" + COMPONENTS + ";)V", false));
            method.instructions.add(new InsnNode(Opcodes.RETURN));
            method.maxStack = 6;
            method.maxLocals = 3;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
}

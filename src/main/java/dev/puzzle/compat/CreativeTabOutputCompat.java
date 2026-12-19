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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** NeoForge makes {@code BuildCreativeModeTabContentsEvent} implement {@code CreativeModeTab.Output}. */
public final class CreativeTabOutputCompat {

    private static final String TARGET = "net/neoforged/neoforge/event/BuildCreativeModeTabContentsEvent";
    private static final String OWNER = TARGET;
    private static final String OUTPUT = "net/minecraft/world/item/CreativeModeTab$Output";
    private static final String TAB = "Lnet/minecraft/world/item/CreativeModeTab$TabVisibility;";

    private CreativeTabOutputCompat() {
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
        boolean changed = false;
        if (!node.interfaces.contains(OUTPUT)) {
            node.interfaces.add(OUTPUT);
            changed = true;
        }
        changed |= add(node, "accept", "(Lnet/minecraft/world/item/ItemStack;" + TAB + ")V",
                "accept", "(Lnet/minecraft/world/item/ItemStack;)V", 1);
        changed |= add(node, "accept", "(Lnet/minecraft/world/level/ItemLike;" + TAB + ")V",
                "accept", "(Lnet/minecraft/world/level/ItemLike;)V", 1);
        changed |= add(node, "remove", "(Lnet/minecraft/world/item/ItemStack;" + TAB + ")V",
                "remove", "(Lnet/minecraft/world/item/ItemStack;)V", 1);
        changed |= addRemoveItemLike(node);
        changed |= add(node, "insertFirst", "(Lnet/minecraft/world/item/ItemStack;" + TAB + ")V",
                "insertFirst", "(Lnet/minecraft/world/item/ItemStack;)V", 1);
        changed |= add(node, "insertBefore", "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;" + TAB + ")V",
                "insertBefore", "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V", 2);
        changed |= add(node, "insertAfter", "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;" + TAB + ")V",
                "insertAfter", "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V", 2);
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: BuildCreativeModeTabContentsEvent implements CreativeModeTab.Output");
        return writer.toByteArray();
    }

    /** Adds {@code remove(ItemLike, TabVisibility)} as {@code remove(new ItemStack(item))} (no ItemLike delegate exists). */
    private static boolean addRemoveItemLike(ClassNode node) {
        String desc = "(Lnet/minecraft/world/level/ItemLike;" + TAB + ")V";
        for (MethodNode method : node.methods) {
            if ("remove".equals(method.name) && desc.equals(method.desc)) {
                return false;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "remove", desc, null, null);
        InsnList body = new InsnList();
        body.add(new VarInsnNode(Opcodes.ALOAD, 0));
        body.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.NEW, "net/minecraft/world/item/ItemStack"));
        body.add(new InsnNode(Opcodes.DUP));
        body.add(new VarInsnNode(Opcodes.ALOAD, 1));
        body.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/world/item/ItemStack", "<init>",
                "(Lnet/minecraft/world/level/ItemLike;)V", false));
        body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, OWNER, "remove",
                "(Lnet/minecraft/world/item/ItemStack;)V", false));
        body.add(new InsnNode(Opcodes.RETURN));
        method.instructions.add(body);
        method.maxStack = 4;
        method.maxLocals = 3;
        node.methods.add(method);
        return true;
    }

    /** Adds a TabVisibility overload delegating to the single-argument method; returns true if added. */
    private static boolean add(ClassNode node, String name, String desc, String delegate, String delegateDesc, int args) {
        for (MethodNode method : node.methods) {
            if (name.equals(method.name) && desc.equals(method.desc)) {
                return false;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        InsnList body = new InsnList();
        body.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int i = 1; i <= args; i++) {
            body.add(new VarInsnNode(Opcodes.ALOAD, i));
        }
        body.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, OWNER, delegate, delegateDesc, false));
        body.add(new InsnNode(Opcodes.RETURN));
        method.instructions.add(body);
        method.maxStack = 1 + args;
        method.maxLocals = 2 + args;
        node.methods.add(method);
        return true;
    }
}

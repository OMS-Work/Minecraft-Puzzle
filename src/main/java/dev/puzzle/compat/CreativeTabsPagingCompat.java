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
import org.objectweb.asm.tree.VarInsnNode;

/** Remaps creative tab coordinates onto pages so custom tabs stay reachable. */
public final class CreativeTabsPagingCompat {
    private static final String TARGET =
            "net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen";
    private static final String DESC = "(Lnet/minecraft/world/item/CreativeModeTab;)I";
    private static final String HELPER = "net/neoforged/neoforge/client/gui/CreativeTabsPaging";
    private static final String HELPER_DESC = "(Lnet/minecraft/client/gui/screens/inventory/"
            + "CreativeModeInventoryScreen;Lnet/minecraft/world/item/CreativeModeTab;)I";
    private static final String VISIBLE_DESC = "(Lnet/minecraft/client/gui/screens/inventory/"
            + "CreativeModeInventoryScreen;Lnet/minecraft/world/item/CreativeModeTab;)Z";

    private CreativeTabsPagingCompat() {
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
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (("isGroupVisible".equals(method.name) || "isClickInTab".equals(method.name))
                    && DESC.replace(")I", ")Z").equals(method.desc)) {
                method.instructions.clear();
                method.tryCatchBlocks.clear();
                method.localVariables = null;
                method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER,
                        "isGroupVisible".equals(method.name) ? "visible" : "clickable",
                        VISIBLE_DESC, false));
                method.instructions.add(new InsnNode(Opcodes.IRETURN));
                method.maxStack = 2;
                method.maxLocals = 2;
                changed = true;
                continue;
            }
            if ("renderTabButton".equals(method.name) && method.desc.startsWith("(Lnet/minecraft/client/gui/GuiGraphics;")) {
                org.objectweb.asm.tree.InsnList guard = new org.objectweb.asm.tree.InsnList();
                org.objectweb.asm.tree.LabelNode proceed = new org.objectweb.asm.tree.LabelNode();
                guard.add(new VarInsnNode(Opcodes.ALOAD, 0));
                guard.add(new VarInsnNode(Opcodes.ALOAD, 2));
                guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "visible", VISIBLE_DESC, false));
                guard.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IFNE, proceed));
                guard.add(new InsnNode(Opcodes.RETURN));
                guard.add(proceed);
                method.instructions.insert(guard);
                for (org.objectweb.asm.tree.AbstractInsnNode insn : method.instructions) {
                    if (insn instanceof org.objectweb.asm.tree.MethodInsnNode call
                            && call.getOpcode() == Opcodes.INVOKEVIRTUAL
                            && "net/minecraft/world/item/CreativeModeTab".equals(call.owner)) {
                        if ("row".equals(call.name) && "()Lnet/minecraft/world/item/CreativeModeTab$Row;".equals(call.desc)) {
                            method.instructions.set(insn, new org.objectweb.asm.tree.MethodInsnNode(
                                    Opcodes.INVOKESTATIC, HELPER, "tabRow",
                                    "(Lnet/minecraft/world/item/CreativeModeTab;)Lnet/minecraft/world/item/CreativeModeTab$Row;", false));
                        } else if ("column".equals(call.name) && "()I".equals(call.desc)) {
                            method.instructions.set(insn, new org.objectweb.asm.tree.MethodInsnNode(
                                    Opcodes.INVOKESTATIC, HELPER, "tabColumn",
                                    "(Lnet/minecraft/world/item/CreativeModeTab;)I", false));
                        }
                    }
                }
                changed = true;
                continue;
            }
            if ("checkTabClicked".equals(method.name) && method.desc.startsWith("(Lnet/minecraft/world/item/CreativeModeTab;")) {
                org.objectweb.asm.tree.InsnList guard = new org.objectweb.asm.tree.InsnList();
                org.objectweb.asm.tree.LabelNode proceed = new org.objectweb.asm.tree.LabelNode();
                guard.add(new VarInsnNode(Opcodes.ALOAD, 0));
                guard.add(new VarInsnNode(Opcodes.ALOAD, 1));
                guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "visible", VISIBLE_DESC, false));
                guard.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IFNE, proceed));
                guard.add(new InsnNode(Opcodes.ICONST_0));
                guard.add(new InsnNode(Opcodes.IRETURN));
                guard.add(proceed);
                method.instructions.insert(guard);
                changed = true;
                continue;
            }
            boolean x = "getTabX".equals(method.name);
            if (!x && !"getTabY".equals(method.name)) {
                continue;
            }
            if (!DESC.equals(method.desc)) {
                continue;
            }
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            method.localVariables = null;
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER,
                    x ? "tabX" : "tabY", HELPER_DESC, false));
            method.instructions.add(new InsnNode(Opcodes.IRETURN));
            method.maxStack = 2;
            method.maxLocals = 2;
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String type1, String type2) {
                return "java/lang/Object";
            }
        };
        node.accept(writer);
        return writer.toByteArray();
    }
}

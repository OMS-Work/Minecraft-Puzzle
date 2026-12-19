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

/**
 * Adds Forge's float-coordinate {@code GuiGraphics.drawString} overloads used by mods compiled
 * against Forge (e.g. MacroKeybinds):
 * <ul>
 *   <li>{@code drawString(Font, String, float, float, int, boolean)} → rounds x/y and calls the
 *       vanilla int-coordinate overload;</li>
 *   <li>{@code drawString(Font, String, float, float, int)} → same without shadow.</li>
 * </ul>
 * Only appended when the overload is absent, so Forge-style jars are untouched.
 */
public final class GuiGraphicsDrawStringCompat {

    private static final String TARGET = "net.minecraft.client.gui.GuiGraphics";
    private static final String VANILLA_INT = "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)I";
    private static final String VANILLA_INT_SHADOW = "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I";
    private static final String FLOAT_SHADOW = "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFIZ)I";
    private static final String FLOAT_PLAIN = "(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFI)I";

    private GuiGraphicsDrawStringCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    private static boolean has(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (name.equals(method.name) && desc.equals(method.desc)) {
                return true;
            }
        }
        return false;
    }

    private static void addStringFloat(ClassNode node, boolean shadow) {
        String desc = shadow ? FLOAT_SHADOW : FLOAT_PLAIN;
        String targetDesc = shadow ? VANILLA_INT_SHADOW : VANILLA_INT;
        int maxLocals = shadow ? 7 : 6;
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "drawString", desc, null, null);
        // this.drawString(font, text, Math.round(x), Math.round(y), color[, shadow]);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        method.instructions.add(new VarInsnNode(Opcodes.FLOAD, 3));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Math", "round", "(F)I", false));
        method.instructions.add(new VarInsnNode(Opcodes.FLOAD, 4));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Math", "round", "(F)I", false));
        method.instructions.add(new VarInsnNode(Opcodes.ILOAD, 5));
        if (shadow) {
            method.instructions.add(new VarInsnNode(Opcodes.ILOAD, 6));
        }
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, node.name, "drawString", targetDesc, false));
        method.instructions.add(new InsnNode(Opcodes.IRETURN));
        method.maxStack = 7;
        method.maxLocals = maxLocals;
        node.methods.add(method);
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        if (!has(node, "drawString", FLOAT_SHADOW) && has(node, "drawString", VANILLA_INT_SHADOW)) {
            addStringFloat(node, true);
            changed = true;
        }
        if (!has(node, "drawString", FLOAT_PLAIN) && has(node, "drawString", VANILLA_INT)) {
            addStringFloat(node, false);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: GuiGraphics float drawString overloads added");
        return writer.toByteArray();
    }
}

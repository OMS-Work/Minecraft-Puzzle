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
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Adds NeoForge's HUD offset counters to {@code Gui}. */
public final class GuiHeightsCompat {

    private static final String TARGET = "net.minecraft.client.gui.Gui";
    private static final String INTERNAL = "net/minecraft/client/gui/Gui";
    private static final String BASE_HEIGHT = "39";

    private GuiHeightsCompat() {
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
        boolean hasLeft = false;
        boolean hasRight = false;
        for (org.objectweb.asm.tree.FieldNode field : node.fields) {
            if ("leftHeight".equals(field.name)) {
                hasLeft = true;
            } else if ("rightHeight".equals(field.name)) {
                hasRight = true;
            }
        }
        if (hasLeft && hasRight) {
            return bytes;
        }
        if (!hasLeft) {
            node.visitField(Opcodes.ACC_PUBLIC, "leftHeight", "I", null, null).visitEnd();
        }
        if (!hasRight) {
            node.visitField(Opcodes.ACC_PUBLIC, "rightHeight", "I", null, null).visitEnd();
        }
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if ("<init>".equals(method.name)) {
                insertReset(method, false);
                patched = true;
            } else if ("render".equals(method.name)
                    && "(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V".equals(method.desc)) {
                insertReset(method, true);
                patched = true;
            }
        }
        if (!patched) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Gui leftHeight/rightHeight HUD offsets added");
        return writer.toByteArray();
    }

    private static void insertReset(MethodNode method, boolean atStart) {
        InsnList reset = new InsnList();
        reset.add(new VarInsnNode(Opcodes.ALOAD, 0));
        reset.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.BIPUSH, Integer.parseInt(BASE_HEIGHT)));
        reset.add(new FieldInsnNode(Opcodes.PUTFIELD, INTERNAL, "leftHeight", "I"));
        reset.add(new VarInsnNode(Opcodes.ALOAD, 0));
        reset.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.BIPUSH, Integer.parseInt(BASE_HEIGHT)));
        reset.add(new FieldInsnNode(Opcodes.PUTFIELD, INTERNAL, "rightHeight", "I"));
        if (atStart) {
            method.instructions.insert(reset);
        } else {
            org.objectweb.asm.tree.AbstractInsnNode ret = method.instructions.getLast();
            while (ret != null && ret.getOpcode() != Opcodes.RETURN) {
                ret = ret.getPrevious();
            }
            if (ret != null) {
                method.instructions.insertBefore(ret, reset);
            } else {
                method.instructions.add(reset);
                method.instructions.add(new InsnNode(Opcodes.RETURN));
            }
        }
    }
}

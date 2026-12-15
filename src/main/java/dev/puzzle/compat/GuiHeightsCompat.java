/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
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

/**
 * Adds NeoForge's HUD offset counters to {@code Gui}.
 *
 * <p>NeoForge patches {@code net.minecraft.client.gui.Gui} with two public instance fields,
 * {@code leftHeight} and {@code rightHeight}, which track the vertical space already used by
 * overlays on the left/right of the hotbar. Mods (AppleSkin, Artifacts, Dragon Survival, Farmer's
 * Delight, PuzzlesLib, Create, ...) read and mutate them when positioning their own HUD layers.
 * Vanilla has no such fields, so we add them and reset them to the NeoForge base offset of 39 at
 * the start of every frame.</p>
 */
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

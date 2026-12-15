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
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Registrate based tabs occasionally contain {@code null} {@code ItemLike} entries when a row only
 * partially replayed. Vanilla throws {@code NullPointerException} and the whole tab is lost; we skip
 * the entry so the remaining items stay visible instead of replacing the page with a placeholder.
 */
public final class CreativeTabNullItemCompat {

    private static final String OUTPUT = "net/minecraft/world/item/CreativeModeTab$Output";

    private CreativeTabNullItemCompat() {
    }

    public static boolean appliesTo(String name) {
        return OUTPUT.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"accept".equals(method.name) || !method.desc.contains("ItemLike")) {
                continue;
            }
            boolean patched = false;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.INVOKESPECIAL || insn.getOpcode() == Opcodes.INVOKEINTERFACE) {
                    patched = true;
                    break;
                }
            }
            if (!patched) {
                continue;
            }
            AbstractInsnNode first = method.instructions.getFirst();
            LabelNode cont = new LabelNode();
            // insertBefore(anchor) keeps appending before the anchor, i.e. in call order.
            method.instructions.insertBefore(first, new VarInsnNode(Opcodes.ALOAD, 1));
            method.instructions.insertBefore(first, new JumpInsnNode(Opcodes.IFNONNULL, cont));
            method.instructions.insertBefore(first, new InsnNode(Opcodes.RETURN));
            method.instructions.insertBefore(first, cont);
            break;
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

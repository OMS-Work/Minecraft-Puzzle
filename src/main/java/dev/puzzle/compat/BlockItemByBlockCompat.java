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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * NeoForge makes {@code Item.byBlock(block)} work for modded block items; vanilla only fills that
 * map for its own registry helper, so modded {@code new BlockItem(...)} stayed invisible to
 * {@code new ItemStack(Block)} (creative tabs then showed empty pages).
 */
public final class BlockItemByBlockCompat {

    private static final String BLOCK_ITEM = "net/minecraft/world/item/BlockItem";
    private static final String ITEM = "net/minecraft/world/item/Item";
    private static final String CTOR =
            "(Lnet/minecraft/world/level/block/Block;Lnet/minecraft/world/item/Item$Properties;)V";

    private BlockItemByBlockCompat() {
    }

    public static boolean appliesTo(String name) {
        return BLOCK_ITEM.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!method.name.equals("<init>") || !method.desc.equals(CTOR)) {
                continue;
            }
            AbstractInsnNode last = method.instructions.getLast();
            while (last != null && last.getOpcode() != Opcodes.RETURN) {
                last = last.getPrevious();
            }
            if (last == null) {
                continue;
            }
            boolean already = false;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof FieldInsnNode field && ITEM.equals(field.owner)
                        && "BY_BLOCK".equals(field.name)) {
                    already = true;
                    break;
                }
            }
            if (already) {
                continue;
            }
            method.instructions.insertBefore(last, new FieldInsnNode(Opcodes.GETSTATIC, ITEM, "BY_BLOCK", "Ljava/util/Map;"));
            method.instructions.insertBefore(last, new VarInsnNode(Opcodes.ALOAD, 1));
            method.instructions.insertBefore(last, new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.insertBefore(last, new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/Map", "put",
                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true));
            method.instructions.insertBefore(last, new InsnNode(Opcodes.POP));
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            return writer.toByteArray();
        }
        return bytes;
    }
}

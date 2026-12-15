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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * NeoForge 21.1 still exposes {@code ItemStack.getTagEnchantments()} (pre-1.20.5 name); vanilla
 * 1.21.1 renamed it to {@code getEnchantments()}. Create 6/its addons call the old name from item
 * bar rendering, which crashed the client as soon as such an item entered the creative grid.
 */
public final class ItemStackEnchantmentsCompat {

    private static final String ITEM_STACK = "net/minecraft/world/item/ItemStack";
    private static final String ENCHANTMENTS = "Lnet/minecraft/world/item/enchantment/ItemEnchantments;";

    private ItemStackEnchantmentsCompat() {
    }

    public static boolean appliesTo(String name) {
        return ITEM_STACK.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("getTagEnchantments".equals(method.name)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "getTagEnchantments",
                "()" + ENCHANTMENTS, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, ITEM_STACK,
                "getEnchantments", "()" + ENCHANTMENTS, false));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 1;
        method.maxLocals = 1;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: added ItemStack.getTagEnchantments()");
        return writer.toByteArray();
    }
}

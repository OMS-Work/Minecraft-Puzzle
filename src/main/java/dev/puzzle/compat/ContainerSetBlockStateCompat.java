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
 * NeoForge overrides {@code setBlockState} in container block entities so an inventory view can
 * drop its cached item handler when the chest changes facing or type. Mods inject into that
 * override by name (lithium's change listener), and Mixin cannot target a method the class only
 * inherits, so the whole mixin is dropped. Declaring the override here restores the seam; the cap
 * invalidation NeoForge performs is unnecessary because Puzzle resolves capabilities per query.
 */
public final class ContainerSetBlockStateCompat {

    private static final String[] TARGETS = {
            "net/minecraft/world/level/block/entity/ChestBlockEntity"
    };
    private static final String BLOCK_STATE = "net/minecraft/world/level/block/state/BlockState";
    private static final String DESC = "(L" + BLOCK_STATE + ";)V";
    private static final String BASE = "net/minecraft/world/level/block/entity/BlockEntity";

    private ContainerSetBlockStateCompat() {
    }

    public static boolean appliesTo(String name) {
        String normalized = name.replace('.', '/');
        for (String target : TARGETS) {
            if (target.equals(normalized)) {
                return true;
            }
        }
        return false;
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("setBlockState".equals(method.name) && DESC.equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode override = new MethodNode(Opcodes.ACC_PUBLIC, "setBlockState", DESC, null, null);
        override.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        override.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        override.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, BASE, "setBlockState", DESC, false));
        override.instructions.add(new InsnNode(Opcodes.RETURN));
        override.maxStack = 2;
        override.maxLocals = 2;
        node.methods.add(override);
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: " + name + ".setBlockState override restored");
        return writer.toByteArray();
    }
}
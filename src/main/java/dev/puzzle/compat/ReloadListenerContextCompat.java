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
import org.objectweb.asm.tree.MethodInsnNode;

/**
 * NeoForge makes vanilla's {@code SimplePreparableReloadListener} extend
 * {@code ContextAwareReloadListener} so mod listeners (e.g. CreateBigCannons) can cast themselves
 * to a mixin accessor targeting that class. Re-parent the vanilla class and retarget its
 * constructor call.
 */
public final class ReloadListenerContextCompat {

    private static final String TARGET = "net.minecraft.server.packs.resources.SimplePreparableReloadListener";
    private static final String NEW_SUPER = "net/neoforged/neoforge/resource/ContextAwareReloadListener";

    private ReloadListenerContextCompat() {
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
        if (NEW_SUPER.equals(node.superName)) {
            return bytes;
        }
        node.superName = NEW_SUPER;
        for (org.objectweb.asm.tree.MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call
                        && call.getOpcode() == Opcodes.INVOKESPECIAL
                        && "java/lang/Object".equals(call.owner)
                        && "<init>".equals(call.name)) {
                    call.owner = NEW_SUPER;
                }
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: SimplePreparableReloadListener now extends ContextAwareReloadListener");
        return writer.toByteArray();
    }
}
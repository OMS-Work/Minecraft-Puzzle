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
import org.objectweb.asm.tree.MethodNode;

/**
 * Shape Shifter Curse's {@code EntityAttributeRegister} only falls back to Fabric's
 * {@code FabricDefaultAttributeRegistry} when the "changed" mod is absent. With Changed loaded it
 * parks attribute builders in a private map that only its mixin ever reads, so every entity of the
 * mod ends up with "has no attributes". Force the Fabric path so the shimmed registry writes
 * straight into {@code DefaultAttributes.SUPPLIERS}.
 */
public final class ShapeShifterCompat {

    private static final String TARGET = "net.onixary.shapeShifterCurseFabric.util.EntityAttributeRegister";

    private ShapeShifterCompat() {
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
            if (!"ShouldUseThisSystem".equals(method.name) || !"()Z".equals(method.desc)) {
                continue;
            }
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            method.instructions.add(new InsnNode(Opcodes.ICONST_0));
            method.instructions.add(new InsnNode(Opcodes.IRETURN));
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: shape-shifter attribute registry forced onto Fabric defaults");
        return writer.toByteArray();
    }
}

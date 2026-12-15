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
 * Configuration compatibility layer: some mods assert that their config holders were frozen by a
 * loader-specific config lifecycle we do not drive yet. The layer treats those holders as frozen
 * instead of aborting startup, so the configs stay readable and the game can boot.
 */
public final class ConfigCompat {

    private ConfigCompat() {
    }

    public static boolean appliesTo(String name) {
        return "fuzs.puzzleslib.impl.core.Freezable".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"fuzs.puzzleslib.impl.core.Freezable".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"isFrozenOrThrow".equals(method.name)) {
                continue;
            }
            method.instructions.clear();
            method.instructions.add(new InsnNode(Opcodes.RETURN));
            method.tryCatchBlocks.clear();
            method.localVariables = null;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] config compat: treated Freezable.isFrozenOrThrow as satisfied");
        return writer.toByteArray();
    }
}

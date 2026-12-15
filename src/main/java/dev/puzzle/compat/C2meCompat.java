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
import org.objectweb.asm.tree.MethodNode;

/**
 * c2me targets an older ChunkMap where the unload queue was a {@code Queue}; 1.21.1 uses a
 * {@code LongSet}. The handler only calls {@code size()}, so retargeting the descriptor is enough.
 */
public final class C2meCompat {

    private C2meCompat() {
    }

    public static boolean appliesTo(String name) {
        return "com.ishland.c2me.opts.scheduling.mixin.general_overheads.MixinThreadedAnvilChunkStorage".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!name.replace('/', '.').equals(
                "com.ishland.c2me.opts.scheduling.mixin.general_overheads.MixinThreadedAnvilChunkStorage")) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"redirectUnloadSize".equals(method.name)
                    || !"(Ljava/util/Queue;)I".equals(method.desc)) {
                continue;
            }
            method.desc = "(Lit/unimi/dsi/fastutil/longs/LongSet;)I";
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && "java/util/Queue".equals(call.owner)) {
                    call.owner = "it/unimi/dsi/fastutil/longs/LongSet";
                    call.itf = true;
                }
            }
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: retargeted c2me unload-size handler to LongSet");
        return writer.toByteArray();
    }
}

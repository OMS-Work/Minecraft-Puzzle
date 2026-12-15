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
 * GeckoLib ships one jar per loader. Puzzle's duplicate-id policy keeps the Fabric variant (lower
 * platform rank), whose {@code GeckoLibClient} is a Fabric {@code ClientModInitializer} with no
 * static {@code init()}. NeoForge mods (Dragon Survival) call {@code GeckoLibClient.init()}, which
 * only registers the model reload listener — the Fabric entrypoint already does that in
 * {@code onInitializeClient()}. Add a no-op static {@code init()} so those mods link.
 */
public final class GeckoLibClientCompat {

    private static final String TARGET = "software.bernie.geckolib.GeckoLibClient";

    private GeckoLibClientCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!TARGET.equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("init".equals(method.name) && "()V".equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "init", "()V", null, null);
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        init.maxStack = 0;
        init.maxLocals = 0;
        node.methods.add(init);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: added GeckoLibClient.init() bridge");
        return writer.toByteArray();
    }
}

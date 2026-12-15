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
 * Jade casts {@code InputConstants.Key} to its accessor interface {@code KeyAccess} to attach a
 * display name. When the accessor mixin is unavailable, implementing the interface directly keeps
 * the cast valid; the display name is simply not stored.
 */
public final class JadeKeyCompat {

    private JadeKeyCompat() {
    }

    public static boolean appliesTo(String name) {
        return "com.mojang.blaze3d.platform.InputConstants$Key".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"com.mojang.blaze3d.platform.InputConstants$Key".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        if (loader == null || loader.getResource("snownee/jade/mixin/KeyAccess.class") == null) {
            return bytes; // Jade is not installed; do not reference its accessor interface
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        String iface = "snownee/jade/mixin/KeyAccess";
        if (node.interfaces.contains(iface)) {
            return bytes;
        }
        node.interfaces.add(iface);
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC,
                "setDisplayName", "(Lnet/minecraft/util/LazyLoadedValue;)V", null, null);
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        method.maxStack = 0;
        method.maxLocals = 2;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: InputConstants$Key implements Jade KeyAccess");
        return writer.toByteArray();
    }
}

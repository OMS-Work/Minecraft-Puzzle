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
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/** Drops owo's outdated component-map wrapper (target removed in 1.21.1) but keeps the accessor. */
public final class OwoComponentCompat {

    private OwoComponentCompat() {
    }

    public static boolean appliesTo(String name) {
        return "io.wispforest.owo.mixin.ext.ComponentMapImplMixin".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"io.wispforest.owo.mixin.ext.ComponentMapImplMixin".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = node.methods.removeIf(method -> "prioritiseDerivedMap".equals(method.name));
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: dropped owo component-map wrapper");
        return writer.toByteArray();
    }
}

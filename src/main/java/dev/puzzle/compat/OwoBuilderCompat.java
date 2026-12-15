/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.io.InputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/**
 * owo-lib's mixin adds the {@code OwoComponentTypeBuilder} interface (with default
 * {@code endec(...)} methods) to {@code DataComponentType.Builder}. Mixins are off by default, so
 * graft the interface here when owo is on the class path; mods then resolve the default methods.
 */
public final class OwoBuilderCompat {

    private static final String TARGET = "net.minecraft.core.component.DataComponentType$Builder";
    private static final String OWO_EXT = "io/wispforest/owo/serialization/OwoComponentTypeBuilder";
    private static final String OWO_CLASS = "io/wispforest/owo/serialization/OwoComponentTypeBuilder.class";

    private OwoBuilderCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        boolean present;
        try (InputStream in = loader.getResourceAsStream(OWO_CLASS)) {
            present = in != null;
        } catch (Throwable ignored) {
            present = false;
        }
        if (!present) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.interfaces != null && node.interfaces.contains(OWO_EXT)) {
            return bytes;
        }
        node.interfaces.add(OWO_EXT);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: owo DataComponentType.Builder extension grafted");
        return writer.toByteArray();
    }
}

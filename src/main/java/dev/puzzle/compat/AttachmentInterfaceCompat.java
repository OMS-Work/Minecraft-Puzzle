/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
package dev.puzzle.compat;

import java.util.ArrayList;
import java.util.List;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/**
 * Adds NeoForge's attachment capability interface to the vanilla roots that own the data.
 *
 * <p>NeoForge does this with its own mixins; without them {@code Player.getData(Supplier)} (used by
 * Dragon Survival) fails with {@link NoSuchMethodError}. The interface carries default methods, so
 * adding it is enough for callers to link.
 */
public final class AttachmentInterfaceCompat {

    private static final String HOLDER = "net/neoforged/neoforge/attachment/IAttachmentHolder";

    private AttachmentInterfaceCompat() {
    }

    public static boolean appliesTo(String name) {
        String internal = name.replace('.', '/');
        return "net/minecraft/world/entity/Entity".equals(internal)
                || "net/minecraft/world/level/block/entity/BlockEntity".equals(internal)
                || "net/minecraft/world/level/Level".equals(internal)
                || "net/minecraft/world/level/chunk/LevelChunk".equals(internal);
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        List<String> interfaces = node.interfaces == null ? new ArrayList<>() : new ArrayList<>(node.interfaces);
        if (interfaces.contains(HOLDER)) {
            return bytes;
        }
        interfaces.add(HOLDER);
        node.interfaces = interfaces;
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] attachment interface added to " + node.name);
        return writer.toByteArray();
    }
}

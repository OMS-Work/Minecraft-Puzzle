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

/**
 * Mods compiled against NeoForge call {@code RegisterMenuScreensEvent.register(MenuType,
 * MenuScreens.ScreenConstructor)}. That nested interface is package-private in the Mojang jar, so
 * the shim declares the overload with an {@code Object} parameter and this patch rewrites its
 * descriptor to the exact NeoForge descriptor.
 */
public final class MenuScreensEventCompat {
    private static final String TARGET = "net.neoforged.neoforge.client.event.RegisterMenuScreensEvent";
    private static final String OLD_DESC = "(Lnet/minecraft/world/inventory/MenuType;Ljava/lang/Object;)V";
    private static final String NEW_DESC = "(Lnet/minecraft/world/inventory/MenuType;"
            + "Lnet/minecraft/client/gui/screens/MenuScreens$ScreenConstructor;)V";

    private MenuScreensEventCompat() {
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
            if ("register".equals(method.name) && OLD_DESC.equals(method.desc)) {
                method.desc = NEW_DESC;
                method.signature = null;
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: RegisterMenuScreensEvent.register descriptor rewritten");
        return writer.toByteArray();
    }
}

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
 * The NeoForge particle event takes {@code ParticleEngine.SpriteParticleRegistration}, a nested type
 * that is package-private in the Mojang jar, so the shim source cannot name it directly. The method
 * is compiled with an {@code Object} parameter and its descriptor is rewritten here to the exact
 * NeoForge descriptor mods call.
 */
public final class ParticleEventSignatureCompat {
    private static final String TARGET = "net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent";
    private static final String OLD_DESC =
            "(Lnet/minecraft/core/particles/ParticleType;Ljava/lang/Object;)V";
    private static final String NEW_DESC = "(Lnet/minecraft/core/particles/ParticleType;"
            + "Lnet/minecraft/client/particle/ParticleEngine$SpriteParticleRegistration;)V";

    private ParticleEventSignatureCompat() {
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
            if ("registerSpriteSet".equals(method.name) && OLD_DESC.equals(method.desc)) {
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
        System.out.println("[Puzzle] compat: RegisterParticleProvidersEvent.registerSpriteSet descriptor rewritten");
        return writer.toByteArray();
    }
}

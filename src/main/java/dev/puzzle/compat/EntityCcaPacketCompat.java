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
 * CCA injects {@code toComponentPacket(...)} into {@code Entity} through its mixin. Puzzle does not
 * run that mixin, so mods compiled against the patched class fail with NoSuchMethodError as soon as
 * they sync a component. Upstream CCA's implementation returns null, so satisfy the linkage with
 * null-returning methods (the bridge shape used by callers and the interface shape).
 */
final class EntityCcaPacketCompat {
    private static final String ENTITY = "net.minecraft.world.entity.Entity";

    private EntityCcaPacketCompat() {
    }

    static boolean appliesTo(String name) {
        return ENTITY.equals(name.replace('/', '.'));
    }

    static byte[] patch(String className, byte[] input, ClassLoader loader) {
        if (dev.puzzle.mixin.MixinSettings.enabled()) {
            return input; // CCA's own mixin provides the bridge when mixins are active
        }
        // Never add a method whose signature points at a class that is not on the classpath:
        // reflection over Entity and any subclass (event-bus subscriber scanning, etc.) resolves
        // declared method descriptors and would throw NoClassDefFoundError for ComponentKey.
        try {
            Class.forName("org.ladysnake.cca.api.v3.component.ComponentKey", false, loader);
        } catch (Throwable absent) {
            return input;
        }
        ClassNode node = new ClassNode();
        new ClassReader(input).accept(node, 0);
        add(node, "(Lorg/ladysnake/cca/api/v3/component/ComponentKey;ZLnet/minecraft/network/RegistryFriendlyByteBuf;)Lorg/ladysnake/cca/internal/base/ComponentUpdatePayload;");
        add(node, "(Lorg/ladysnake/cca/api/v3/component/ComponentKey;ZLnet/minecraft/network/RegistryFriendlyByteBuf;)Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;");
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static void add(ClassNode node, String desc) {
        for (MethodNode m : node.methods) {
            if (m.name.equals("toComponentPacket") && m.desc.equals(desc)) {
                return;
            }
        }
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "toComponentPacket", desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(m);
        System.out.println("[Puzzle] compat: Entity.toComponentPacket bridge added");
    }
}

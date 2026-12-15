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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Registry freezing rejects registries that still hold intrusive holders nobody bound. Create builds
 * several of its own registries with intrusive holders and, through registrate, binds them from
 * registration callbacks; when a registration is skipped the leftover holder aborts the whole
 * server startup with {@code Some intrusive holders were not registered}.
 *
 * <p>Dropping the leftover holders at the start of {@code freeze()} is safe for Puzzle: the entries
 * were never visible before either, and letting them abort startup would take every other mod down
 * with them.
 */
public final class MappedRegistryFreezeCompat {
    private static final String TARGET = "net.minecraft.core.MappedRegistry";
    private static final String FIELD = "unregisteredIntrusiveHolders";

    private MappedRegistryFreezeCompat() {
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
        for (MethodNode method : node.methods) {
            if (!"freeze".equals(method.name) || !"()Lnet/minecraft/core/Registry;".equals(method.desc)) {
                continue;
            }
            InsnList drop = new InsnList();
            drop.add(new VarInsnNode(Opcodes.ALOAD, 0));
            drop.add(new FieldInsnNode(Opcodes.GETFIELD, TARGET.replace('.', '/'), FIELD, "Ljava/util/Map;"));
            drop.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/LateRegistryBridge",
                    "saveIntrusive", "(Ljava/lang/Object;)V", false));
            drop.add(new VarInsnNode(Opcodes.ALOAD, 0));
            drop.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ACONST_NULL));
            drop.add(new FieldInsnNode(Opcodes.PUTFIELD, TARGET.replace('.', '/'), FIELD, "Ljava/util/Map;"));
            method.instructions.insert(drop);
            break;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
}

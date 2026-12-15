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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Adds NeoForge's {@code Entity.getPersistentData()} / {@code setPersistentData(CompoundTag)}. */
public final class EntityPersistentDataCompat {
    private static final String TARGET = "net/minecraft/world/entity/Entity";

    private EntityPersistentDataCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.methods.stream().anyMatch(m -> "getPersistentData".equals(m.name))) {
            return bytes;
        }
        MethodNode get = new MethodNode(Opcodes.ACC_PUBLIC, "getPersistentData",
                "()Lnet/minecraft/nbt/CompoundTag;", null, null);
        get.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        get.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/neoforged/neoforge/common/PersistentDataHelper",
                "get", "(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/nbt/CompoundTag;", false));
        get.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(get);
        MethodNode set = new MethodNode(Opcodes.ACC_PUBLIC, "setPersistentData",
                "(Lnet/minecraft/nbt/CompoundTag;)V", null, null);
        set.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        set.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        set.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/neoforged/neoforge/common/PersistentDataHelper",
                "set", "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/nbt/CompoundTag;)V", false));
        set.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(set);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: entity persistent data added");
        return writer.toByteArray();
    }
}

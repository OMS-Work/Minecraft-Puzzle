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

/**
 * NeoForge adds a two-argument {@code SavedData.Factory(Supplier, BiFunction)} constructor that
 * forwards to the vanilla three-argument constructor with {@code DataFixTypes} unset. Mods use it
 * for saved-data factories without data fixing; the vanilla class only has the three-arg form.
 */
public final class SavedDataFactoryCompat {

    private static final String TARGET = "net.minecraft.world.level.saveddata.SavedData$Factory";
    private static final String TARGET_INTERNAL = "net/minecraft/world/level/saveddata/SavedData$Factory";
    private static final String DESC = "(Ljava/util/function/Supplier;Ljava/util/function/BiFunction;)V";

    private SavedDataFactoryCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode m : node.methods) {
            if ("<init>".equals(m.name) && DESC.equals(m.desc)) {
                return bytes;
            }
        }
        MethodNode ctor = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", DESC, null, null);
        ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        ctor.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        ctor.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, TARGET_INTERNAL, "<init>",
                "(Ljava/util/function/Supplier;Ljava/util/function/BiFunction;Lnet/minecraft/util/datafix/DataFixTypes;)V",
                false));
        ctor.instructions.add(new InsnNode(Opcodes.RETURN));
        ctor.maxLocals = 3;
        ctor.maxStack = 4;
        node.methods.add(ctor);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: SavedData.Factory two-argument constructor added");
        return writer.toByteArray();
    }
}

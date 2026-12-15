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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * NeoForge's data maps expose {@code Holder#getData(DataMapType)}. Puzzle does not run the data map
 * loader yet, so the method is added as a default returning {@code null} (absent data), which is
 * exactly what mods see when no data map entry exists.
 */
public final class HolderDataMapCompat {

    private static final String TARGET = "net/minecraft/core/Holder";
    private static final String METHOD = "getData";
    private static final String DESC = "(Lnet/neoforged/neoforge/registries/datamaps/DataMapType;)Ljava/lang/Object;";

    private HolderDataMapCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (METHOD.equals(method.name) && DESC.equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, METHOD, DESC,
                "()Lnet/neoforged/neoforge/registries/datamaps/DataMapType;", null);
        method.access = Opcodes.ACC_PUBLIC;
        InsnList body = new InsnList();
        body.add(new InsnNode(Opcodes.ACONST_NULL));
        body.add(new InsnNode(Opcodes.ARETURN));
        method.instructions.add(body);
        method.maxStack = 1;
        method.maxLocals = 2;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Holder.getData(DataMapType) added");
        return writer.toByteArray();
    }
}

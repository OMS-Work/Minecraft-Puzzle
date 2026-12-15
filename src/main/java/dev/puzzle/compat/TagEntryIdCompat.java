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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Adds Fabric API's {@code TagEntry.fabric_getId()} (shadows id) used by fabric-tag-api mixins. */
public final class TagEntryIdCompat {
    private static final String TARGET = "net/minecraft/tags/TagEntry";

    private TagEntryIdCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.methods.stream().anyMatch(m -> "fabric_getId".equals(m.name))) {
            return bytes;
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "fabric_getId",
                "()Lnet/minecraft/resources/ResourceLocation;", null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, TARGET, "id",
                "Lnet/minecraft/resources/ResourceLocation;"));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: TagEntry.fabric_getId added");
        return writer.toByteArray();
    }
}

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
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * PuzzlesLib's Fabric variant declares a Mixin accessor interface
 * {@code fuzs.puzzleslib.fabric.mixin.accessor.PackRepositoryFabricAccessor} with
 * {@code puzzleslib$getSources}/{@code puzzleslib$setSources}, and casts a vanilla
 * {@code PackRepository} to it. Upstream Mixin would make {@code PackRepository} implement the
 * interface; Puzzle's Mixin engine does not apply, so the cast throws {@code ClassCastException}
 * (visualworkbench / easymagic). This patch adds the interface and implements both accessors against
 * the existing {@code sources} field (un-finaled so the setter can write it).
 */
public final class PackRepositoryAccessorCompat {

    private static final String TARGET = "net.minecraft.server.packs.repository.PackRepository";
    private static final String INTERNAL = "net/minecraft/server/packs/repository/PackRepository";
    private static final String ACCESSOR = "fuzs/puzzleslib/fabric/mixin/accessor/PackRepositoryFabricAccessor";
    private static final String SET_DESC = "(Ljava/util/Set;)V";
    private static final String SOURCES_DESC = "Ljava/util/Set;";

    private PackRepositoryAccessorCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!TARGET.equals(name.replace('/', '.'))) {
            return bytes;
        }
        // Only graft the PuzzlesLib accessor interface when PuzzlesLib is actually present;
        // otherwise defining PackRepository would fail with NoClassDefFoundError.
        if (loader == null || loader.getResource(ACCESSOR + ".class") == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        if (node.interfaces == null) {
            node.interfaces = new java.util.ArrayList<>();
        }
        if (!node.interfaces.contains(ACCESSOR)) {
            node.interfaces.add(ACCESSOR);
            changed = true;
        }

        FieldNode sources = null;
        for (FieldNode field : node.fields) {
            if ("sources".equals(field.name) && SOURCES_DESC.equals(field.desc)) {
                sources = field;
                break;
            }
        }
        if (sources == null) {
            return bytes;
        }
        if ((sources.access & Opcodes.ACC_FINAL) != 0) {
            sources.access &= ~Opcodes.ACC_FINAL;
            changed = true;
        }

        if (!hasMethod(node, "puzzleslib$getSources", "()" + SOURCES_DESC)) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "puzzleslib$getSources",
                    "()" + SOURCES_DESC, null, null);
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, INTERNAL, "sources", SOURCES_DESC));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.maxStack = 1;
            m.maxLocals = 1;
            node.methods.add(m);
            changed = true;
        }

        if (!hasMethod(node, "puzzleslib$setSources", SET_DESC)) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "puzzleslib$setSources",
                    SET_DESC, null, null);
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, INTERNAL, "sources", SOURCES_DESC));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            m.maxStack = 2;
            m.maxLocals = 2;
            node.methods.add(m);
            changed = true;
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: PackRepository implements PackRepositoryFabricAccessor");
        return writer.toByteArray();
    }

    private static boolean hasMethod(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (name.equals(method.name) && desc.equals(method.desc)) {
                return true;
            }
        }
        return false;
    }
}

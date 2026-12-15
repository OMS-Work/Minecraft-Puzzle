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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * NeoForge exposes {@code Item.TooltipContext.level()}; mods compiled against it fail to link on
 * vanilla. The vanilla interface only has {@code getLevel()}, so add the alias.
 */
public final class TooltipContextCompat {

    private static final String TARGET = "net/minecraft/world/item/Item$TooltipContext";

    private TooltipContextCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("level".equals(method.name) && "()Lnet/minecraft/world/level/Level;".equals(method.desc)) {
                return bytes;
            }
        }
        if (!"getLevel".equals("level")) {
            // NeoForge also exposes TooltipContext#getLevel(); default null, overridden by $2 below.
            MethodNode getLevel = new MethodNode(Opcodes.ACC_PUBLIC, "getLevel",
                    "()Lnet/minecraft/world/level/Level;", null, null);
            InsnList getCode = new InsnList();
            getCode.add(new InsnNode(Opcodes.ACONST_NULL));
            getCode.add(new InsnNode(Opcodes.ARETURN));
            getLevel.instructions = getCode;
            node.methods.add(getLevel);
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "level",
                "()Lnet/minecraft/world/level/Level;", null, null);
        InsnList code = new InsnList();
        code.add(new VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, TARGET, "getLevel",
                "()Lnet/minecraft/world/level/Level;", true));
        code.add(new InsnNode(Opcodes.ARETURN));
        method.instructions = code;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] tooltip context: added level()");
        return writer.toByteArray();
    }
}

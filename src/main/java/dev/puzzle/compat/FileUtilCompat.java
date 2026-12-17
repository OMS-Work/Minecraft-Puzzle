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
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * {@code FileUtil.decomposePath("")} fails on 1.21.1, so every vanilla pack implementation that
 * forwards an empty path into it ({@code PathPackResources}, {@code VanillaPackResources}, and
 * Moonlight's copy) logs {@code Invalid path ''} and returns no resources. Some mods list a
 * namespace root with {@code path=""}; treat that as an empty path segment list instead.
 */
public final class FileUtilCompat {

    private static final String TARGET = "net.minecraft.FileUtil";
    private static final String METHOD_DESC = "(Ljava/lang/String;)Lcom/mojang/serialization/DataResult;";

    private FileUtilCompat() {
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
            if ("decomposePath".equals(method.name) && METHOD_DESC.equals(method.desc)) {
                LabelNode original = new LabelNode();
                InsnList insert = new InsnList();
                insert.add(new VarInsnNode(Opcodes.ALOAD, 0));
                insert.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "java/lang/String", "isEmpty", "()Z",
                        false));
                insert.add(new JumpInsnNode(Opcodes.IFEQ, original));
                insert.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/util/Collections", "emptyList",
                        "()Ljava/util/List;", false));
                insert.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/mojang/serialization/DataResult", "success",
                        "(Ljava/lang/Object;)Lcom/mojang/serialization/DataResult;", false));
                insert.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ARETURN));
                insert.add(original);
                method.instructions.insert(insert);
                changed = true;
                break;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
            @Override
            protected String getCommonSuperClass(String first, String second) {
                return "java/lang/Object";
            }
        };
        node.accept(writer);
        System.out.println("[Puzzle] compat: FileUtil.decomposePath accepts empty path");
        return writer.toByteArray();
    }
}
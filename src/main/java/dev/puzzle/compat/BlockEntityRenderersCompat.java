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
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mod can hand {@code BlockEntityRenderers.register} a null type when the block entity type it
 * looks up never got registered. Vanilla happily stores the null key and then dies while building
 * the renderer map, which takes the whole client down.
 *
 * <p>Dropping the null registration loses one renderer instead of the game.
 */
public final class BlockEntityRenderersCompat {
    private static final String TARGET = "net.minecraft.client.renderer.blockentity.BlockEntityRenderers";
    private static final String DESC = "(Lnet/minecraft/world/level/block/entity/BlockEntityType;"
            + "Lnet/minecraft/client/renderer/blockentity/BlockEntityRendererProvider;)V";

    private BlockEntityRenderersCompat() {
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
            if (!"register".equals(method.name) || !DESC.equals(method.desc)) {
                continue;
            }
            LabelNode keep = new LabelNode();
            InsnList guard = new InsnList();
            guard.add(new VarInsnNode(Opcodes.ALOAD, 0)); // static: local 0 is the type
            guard.add(new JumpInsnNode(Opcodes.IFNONNULL, keep));
            guard.add(new InsnNode(Opcodes.RETURN));
            guard.add(keep);
            method.instructions.insert(guard);
            break;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String a, String b) {
                return "java/lang/Object";
            }
        };
        node.accept(writer);
        return writer.toByteArray();
    }
}

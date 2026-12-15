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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ListIterator;

/**
 * NeoForge patches {@code BlockEntity} with onLoad/onChunkUnload/getCapability/getSelf lifecycle
 * hooks. Vanilla 1.21.1 has none of them, so every NeoForge machine that registers itself into a
 * network/tick scheduler in onLoad never fires, and any getCapability call throws
 * NoSuchMethodError. We add the IBlockEntityExtension interface (whose defaults provide the hooks)
 * to the vanilla class and wire onLoad -> setLevel(level != null), onChunkUnload -> setRemoved().
 */
public final class BlockEntityExtensionCompat {

    private static final String TARGET = "net/minecraft/world/level/block/entity/BlockEntity";
    private static final String EXTENSION = "net/neoforged/neoforge/common/extensions/IBlockEntityExtension";

    private BlockEntityExtensionCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        if (node.interfaces == null || !node.interfaces.contains(EXTENSION)) {
            node.interfaces.add(EXTENSION);
            changed = true;
        }

        for (MethodNode method : node.methods) {
            if ("setLevel".equals(method.name)
                    && "(Lnet/minecraft/world/level/Level;)V".equals(method.desc)) {
                if (injectOnLoadTrigger(method)) {
                    changed = true;
                }
            } else if ("setRemoved".equals(method.name) && "()V".equals(method.desc)) {
                if (injectOnChunkUnloadTrigger(method)) {
                    changed = true;
                }
            }
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: BlockEntity extension interface + lifecycle hooks added");
        return writer.toByteArray();
    }

    /** Insert {@code if (this.level != null) this.onLoad();} just before the method return. */
    private static boolean injectOnLoadTrigger(MethodNode method) {
        AbstractInsnNode ret = findLastReturn(method);
        if (ret == null) {
            return false;
        }
        InsnList insn = new InsnList();
        LabelNode skip = new LabelNode();
        insn.add(new VarInsnNode(Opcodes.ALOAD, 0));
        insn.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETFIELD,
                TARGET, "level", "Lnet/minecraft/world/level/Level;"));
        insn.add(new JumpInsnNode(Opcodes.IFNULL, skip));
        insn.add(new VarInsnNode(Opcodes.ALOAD, 0));
        insn.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, TARGET, "onLoad", "()V", false));
        insn.add(skip);
        method.instructions.insertBefore(ret, insn);
        return true;
    }

    /** Insert {@code this.onChunkUnload();} just before the method return. */
    private static boolean injectOnChunkUnloadTrigger(MethodNode method) {
        AbstractInsnNode ret = findLastReturn(method);
        if (ret == null) {
            return false;
        }
        InsnList insn = new InsnList();
        insn.add(new VarInsnNode(Opcodes.ALOAD, 0));
        insn.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, TARGET, "onChunkUnload", "()V", false));
        method.instructions.insertBefore(ret, insn);
        return true;
    }

    private static AbstractInsnNode findLastReturn(MethodNode method) {
        AbstractInsnNode last = null;
        ListIterator<AbstractInsnNode> it = method.instructions.iterator();
        while (it.hasNext()) {
            AbstractInsnNode insn = it.next();
            if (insn.getOpcode() == Opcodes.RETURN) {
                last = insn;
            }
        }
        return last;
    }
}

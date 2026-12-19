/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
package dev.puzzle.compat;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;

/** Vanilla {@code LivingEntity.playBlockFallSound} builds the {@code BlockPos} inline on the operand stack, while NeoForge keeps it in a local named {@code standingPos} so mods can redirect the… */
public final class LivingEntityFallSoundCompat {

    private static final String TARGET = "net/minecraft/world/entity/LivingEntity";
    private static final String METHOD = "playBlockFallSound";
    private static final String BLOCK_POS = "net/minecraft/core/BlockPos";
    private static final String LOCAL_NAME = "standingPos";

    private LivingEntityFallSoundCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        MethodNode method = null;
        for (MethodNode candidate : node.methods) {
            if (METHOD.equals(candidate.name) && "()V".equals(candidate.desc)) {
                method = candidate;
                break;
            }
        }
        if (method == null || hasLocal(method)) {
            return bytes;
        }
        AbstractInsnNode constructor = findBlockPosConstructor(method);
        if (constructor == null) {
            return bytes;
        }
        int slot = method.maxLocals;
        method.maxLocals += 1;
        LabelNode start = new LabelNode();
        InsnList insn = new InsnList();
        insn.add(start);
        insn.add(new VarInsnNode(Opcodes.ASTORE, slot));
        insn.add(new VarInsnNode(Opcodes.ALOAD, slot));
        method.instructions.insert(constructor, insn);
        LabelNode end = lastLabel(method);
        method.localVariables.add(new LocalVariableNode(LOCAL_NAME,
                "L" + BLOCK_POS + ";", null, start, end, slot));
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: LivingEntity.playBlockFallSound keeps its position in a local");
        return writer.toByteArray();
    }

    private static boolean hasLocal(MethodNode method) {
        if (method.localVariables == null) {
            method.localVariables = new ArrayList<>();
        }
        for (LocalVariableNode local : method.localVariables) {
            if (("L" + BLOCK_POS + ";").equals(local.desc)) {
                return true;
            }
        }
        return false;
    }

    /** Finds {@code new BlockPos(int, int, int)} and returns its constructor invocation. */
    private static AbstractInsnNode findBlockPosConstructor(MethodNode method) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn.getOpcode() != Opcodes.NEW || !(insn instanceof TypeInsnNode type)
                    || !BLOCK_POS.equals(type.desc)) {
                continue;
            }
            AbstractInsnNode cursor = insn.getNext();
            if (cursor == null || cursor.getOpcode() != Opcodes.DUP) {
                continue;
            }
            for (int loads = 0; loads < 3 && cursor != null && cursor.getOpcode() == Opcodes.ILOAD; loads++) {
                cursor = cursor.getNext();
            }
            if (cursor instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL
                    && BLOCK_POS.equals(call.owner) && "<init>".equals(call.name)) {
                return call;
            }
        }
        return null;
    }

    private static LabelNode lastLabel(MethodNode method) {
        for (AbstractInsnNode insn = method.instructions.getLast(); insn != null; insn = insn.getPrevious()) {
            if (insn instanceof LabelNode label) {
                return label;
            }
        }
        LabelNode label = new LabelNode();
        method.instructions.add(label);
        return label;
    }
}

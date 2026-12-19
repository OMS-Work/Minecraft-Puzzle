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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** NeoForge splits the notification tail of {@code Level.setBlock} into {@code markAndNotifyBlock(BlockPos, LevelChunk, BlockState, BlockState, int, int)} and calls it from {@code setBlock}. */
public final class LevelMarkAndNotifyCompat {

    private static final String TARGET = "net/minecraft/world/level/Level";
    private static final String BLOCK_POS = "net/minecraft/core/BlockPos";
    private static final String CHUNK = "net/minecraft/world/level/chunk/LevelChunk";
    private static final String BLOCK_STATE = "net/minecraft/world/level/block/state/BlockState";
    private static final String SET_BLOCK = "setBlock";
    private static final String SET_BLOCK_DESC = "(L" + BLOCK_POS + ";L" + BLOCK_STATE + ";II)Z";
    private static final String SEAM = "markAndNotifyBlock";
    private static final String SEAM_DESC = "(L" + BLOCK_POS + ";L" + CHUNK + ";L" + BLOCK_STATE + ";"
            + "L" + BLOCK_STATE + ";II)V";
    private static final String STATE_CHANGE_DESC = "(L" + BLOCK_POS + ";L" + BLOCK_STATE + ";"
            + "L" + BLOCK_STATE + ")V";

    private LevelMarkAndNotifyCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (SEAM.equals(method.name) && SEAM_DESC.equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode setBlock = null;
        for (MethodNode method : node.methods) {
            if (SET_BLOCK.equals(method.name) && SET_BLOCK_DESC.equals(method.desc)) {
                setBlock = method;
                break;
            }
        }
        if (setBlock == null) {
            return bytes;
        }
        MethodInsnNode hook = findStateChange(setBlock);
        if (hook == null) {
            return bytes;
        }
        int chunkSlot = astoreAfter(setBlock, TARGET, "getChunkAt", "(L" + BLOCK_POS + ";)L" + CHUNK + ";");
        int oldSlot = astoreAfter(setBlock, CHUNK, "setBlockState",
                "(L" + BLOCK_STATE + ";Z)L" + BLOCK_STATE + ";");
        if (chunkSlot < 0 || oldSlot < 0) {
            return bytes;
        }
        InsnList call = new InsnList();
        call.add(new VarInsnNode(Opcodes.ALOAD, 0));
        call.add(new VarInsnNode(Opcodes.ALOAD, 1));
        call.add(new VarInsnNode(Opcodes.ALOAD, chunkSlot));
        call.add(new VarInsnNode(Opcodes.ALOAD, oldSlot));
        call.add(new VarInsnNode(Opcodes.ALOAD, 2));
        call.add(new VarInsnNode(Opcodes.ILOAD, 3));
        call.add(new VarInsnNode(Opcodes.ILOAD, 4));
        call.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, TARGET, SEAM, SEAM_DESC, false));
        setBlock.instructions.insertBefore(hook, call);
        setBlock.instructions.remove(hook);

        MethodNode seam = new MethodNode(Opcodes.ACC_PUBLIC, SEAM, SEAM_DESC, null, null);
        seam.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        seam.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        seam.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        seam.instructions.add(new VarInsnNode(Opcodes.ALOAD, 4));
        seam.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, TARGET, "onBlockStateChange",
                STATE_CHANGE_DESC, false));
        seam.instructions.add(new InsnNode(Opcodes.RETURN));
        seam.maxStack = 4;
        seam.maxLocals = 7;
        node.methods.add(seam);

        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Level.markAndNotifyBlock seam added");
        return writer.toByteArray();
    }

    private static MethodInsnNode findStateChange(MethodNode method) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKEVIRTUAL
                    && TARGET.equals(call.owner) && "onBlockStateChange".equals(call.name)
                    && STATE_CHANGE_DESC.equals(call.desc)) {
                return call;
            }
        }
        return null;
    }

    /** Slot written right after the given call, or {@code -1}. */
    private static int astoreAfter(MethodNode method, String owner, String name, String desc) {
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (!(insn instanceof MethodInsnNode call) || !owner.equals(call.owner)
                    || !name.equals(call.name) || !desc.equals(call.desc)) {
                continue;
            }
            for (AbstractInsnNode next = call.getNext(); next != null; next = next.getNext()) {
                if (next instanceof VarInsnNode store && store.getOpcode() == Opcodes.ASTORE) {
                    return store.var;
                }
                if (next.getOpcode() >= 0 && next.getOpcode() != Opcodes.POP) {
                    break;
                }
            }
        }
        return -1;
    }
}

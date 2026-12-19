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

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Drains the client task queue while {@code Minecraft.doWorldLoad} waits for the loading overlay. Vanilla's wait loop calls {@code runTick(false)}, which skips {@code runAllTasks()}. */
public final class MinecraftTaskDrainCompat {

    private static final String MINECRAFT = "net/minecraft/client/Minecraft";

    private MinecraftTaskDrainCompat() {
    }

    public static boolean appliesTo(String className) {
        return MINECRAFT.equals(className);
    }

    public static byte[] patch(String className, byte[] bytes) {
        ClassNode node = new ClassNode();
        new org.objectweb.asm.ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"doWorldLoad".equals(method.name)) {
                continue;
            }
            AbstractInsnNode sleep = null;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call && "java/lang/Thread".equals(call.owner)
                        && "sleep".equals(call.name)) {
                    sleep = insn;
                    break;
                }
            }
            if (sleep == null) {
                return bytes;
            }
            LabelNode loopHead = null;
            for (AbstractInsnNode insn = sleep; insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call && "handleDelayedCrash".equals(call.name)) {
                    for (AbstractInsnNode after = insn.getNext(); after != null; after = after.getNext()) {
                        if (after instanceof JumpInsnNode jump && jump.getOpcode() == Opcodes.GOTO) {
                            loopHead = jump.label;
                            break;
                        }
                    }
                    break;
                }
            }
            if (loopHead == null) {
                return bytes;
            }
            InsnList drain = new InsnList();
            drain.add(new VarInsnNode(Opcodes.ALOAD, 0));
            drain.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, MINECRAFT, "runAllTasks", "()V", false));
            method.instructions.insert(loopHead, drain);
            org.objectweb.asm.ClassWriter writer = new org.objectweb.asm.ClassWriter(
                    org.objectweb.asm.ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            System.out.println("[Puzzle] compat: doWorldLoad drains client tasks while waiting");
            return writer.toByteArray();
        }
        return bytes;
    }
}

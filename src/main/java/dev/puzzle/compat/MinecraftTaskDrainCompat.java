/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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

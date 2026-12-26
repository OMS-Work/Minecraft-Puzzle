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

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Mirrors NeoForge's Player.getDigSpeed(BlockState, BlockPos) split out of getDestroySpeed so mods
 * injecting into the NeoForge method (e.g. Artifacts' sinking ability) do not fail the whole Player
 * class and drop every other Player mixin.
 */
public final class PlayerDigSpeedCompat {

    private static final String TARGET = "net/minecraft/world/entity/player/Player";
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";
    private static final String DESTROY_DESC = "(" + STATE + ")F";
    private static final String DIG_DESC = "(" + STATE + POS + ")F";
    private static final String DIG_NAME = "getDigSpeed";

    private PlayerDigSpeedCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        MethodNode original = null;
        for (MethodNode method : node.methods) {
            if (DIG_NAME.equals(method.name) && DIG_DESC.equals(method.desc)) {
                return bytes;
            }
            if ("getDestroySpeed".equals(method.name) && DESTROY_DESC.equals(method.desc)) {
                original = method;
            }
        }
        if (original == null) {
            return bytes;
        }

        MethodNode dig = new MethodNode(Opcodes.ACC_PUBLIC, DIG_NAME, DIG_DESC, null, null);
        dig.instructions = original.instructions;
        dig.tryCatchBlocks = original.tryCatchBlocks;
        dig.localVariables = original.localVariables;
        dig.visibleLocalVariableAnnotations = original.visibleLocalVariableAnnotations;
        dig.invisibleLocalVariableAnnotations = original.invisibleLocalVariableAnnotations;
        dig.maxStack = original.maxStack;
        dig.maxLocals = original.maxLocals + 1;
        original.instructions = new InsnList();
        original.tryCatchBlocks = new java.util.ArrayList<>();
        original.localVariables = null;
        original.visibleLocalVariableAnnotations = null;
        original.invisibleLocalVariableAnnotations = null;

        // The new method has one extra parameter (BlockPos at slot 2), shifting every local
        // variable index >= 2 up by one.
        for (AbstractInsnNode insn = dig.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof VarInsnNode var && var.var >= 2) {
                var.var += 1;
            } else if (insn instanceof IincInsnNode iinc && iinc.var >= 2) {
                iinc.var += 1;
            }
        }
        if (dig.localVariables != null) {
            for (LocalVariableNode local : dig.localVariables) {
                if (local.index >= 2) {
                    local.index += 1;
                }
            }
        }
        node.methods.add(dig);

        original.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        original.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        original.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        original.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, TARGET, DIG_NAME, DIG_DESC, false));
        original.instructions.add(new InsnNode(Opcodes.FRETURN));
        original.maxStack = 3;
        original.maxLocals = 2;

        boolean hasToolOverload = false;
        for (MethodNode method : node.methods) {
            if ("hasCorrectToolForDrops".equals(method.name)
                    && ("(" + STATE + "Lnet/minecraft/world/level/Level;" + POS + ")Z").equals(method.desc)) {
                hasToolOverload = true;
            }
        }
        if (!hasToolOverload) {
            MethodNode tool = new MethodNode(Opcodes.ACC_PUBLIC, "hasCorrectToolForDrops",
                    "(" + STATE + "Lnet/minecraft/world/level/Level;" + POS + ")Z", null, null);
            tool.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            tool.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            tool.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, TARGET, "hasCorrectToolForDrops", DESTROY_DESC.replace(")F", ")Z"), false));
            tool.instructions.add(new InsnNode(Opcodes.IRETURN));
            tool.maxStack = 2;
            tool.maxLocals = 4;
            node.methods.add(tool);
        }

        FrameSafeWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Player.getDigSpeed(BlockState, BlockPos) added");
        return writer.toByteArray();
    }
}

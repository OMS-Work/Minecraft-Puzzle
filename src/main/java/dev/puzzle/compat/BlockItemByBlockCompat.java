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
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** NeoForge makes {@code Item.byBlock(block)} work for modded block items; vanilla only fills that map for its own registry helper, so modded {@code new BlockItem(...)} stayed invisible to {@code new… */
public final class BlockItemByBlockCompat {

    private static final String BLOCK_ITEM = "net/minecraft/world/item/BlockItem";
    private static final String ITEM = "net/minecraft/world/item/Item";
    private static final String CTOR =
            "(Lnet/minecraft/world/level/block/Block;Lnet/minecraft/world/item/Item$Properties;)V";

    private BlockItemByBlockCompat() {
    }

    public static boolean appliesTo(String name) {
        return BLOCK_ITEM.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!method.name.equals("<init>") || !method.desc.equals(CTOR)) {
                continue;
            }
            AbstractInsnNode last = method.instructions.getLast();
            while (last != null && last.getOpcode() != Opcodes.RETURN) {
                last = last.getPrevious();
            }
            if (last == null) {
                continue;
            }
            boolean already = false;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof FieldInsnNode field && ITEM.equals(field.owner)
                        && "BY_BLOCK".equals(field.name)) {
                    already = true;
                    break;
                }
            }
            if (already) {
                continue;
            }
            method.instructions.insertBefore(last, new FieldInsnNode(Opcodes.GETSTATIC, ITEM, "BY_BLOCK", "Ljava/util/Map;"));
            method.instructions.insertBefore(last, new VarInsnNode(Opcodes.ALOAD, 1));
            method.instructions.insertBefore(last, new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.insertBefore(last, new MethodInsnNode(Opcodes.INVOKEINTERFACE, "java/util/Map", "put",
                    "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", true));
            method.instructions.insertBefore(last, new InsnNode(Opcodes.POP));
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            return writer.toByteArray();
        }
        return bytes;
    }
}

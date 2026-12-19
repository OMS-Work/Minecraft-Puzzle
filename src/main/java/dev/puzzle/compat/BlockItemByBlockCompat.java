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

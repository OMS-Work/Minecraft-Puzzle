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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Debug aid: prints the payload-decode failure cause before {@code IdDispatchCodec} wraps it. */
public final class IdDispatchDebugCompat {

    public static boolean appliesTo(String name) {
        if (name.contains("IdDispatch")) {
            System.err.println("[Puzzle] iddispatch seen: " + name);
        }
        boolean hit = "net.minecraft.network.codec.IdDispatchCodec".equals(name);
        if (hit) {
            System.err.println("[Puzzle] iddispatch debug: patching " + name);
        }
        return hit;
    }

    public static byte[] patch(String name, byte[] input) {
        ClassNode node = new ClassNode();
        new ClassReader(input).accept(node, 0);
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"decode".equals(method.name)) {
                continue;
            }
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (!(insn instanceof VarInsnNode var) || var.getOpcode() != Opcodes.ASTORE || var.var != 4) {
                    continue;
                }
                AbstractInsnNode next = insn.getNext();
                while (next instanceof org.objectweb.asm.tree.LabelNode
                        || next instanceof org.objectweb.asm.tree.LineNumberNode) {
                    next = next.getNext();
                }
                if (!(next instanceof TypeInsnNode type) || type.getOpcode() != Opcodes.NEW
                        || !"io/netty/handler/codec/DecoderException".equals(type.desc)) {
                    continue;
                }
                method.instructions.insert(insn, new MethodInsnNode(Opcodes.INVOKEVIRTUAL,
                        "java/lang/Throwable", "printStackTrace", "()V", false));
                method.instructions.insert(insn, new VarInsnNode(Opcodes.ALOAD, 4));
                patched = true;
            }
        }
        System.err.println("[Puzzle] iddispatch debug: patched=" + patched);
        if (!patched) {
            return input;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
}

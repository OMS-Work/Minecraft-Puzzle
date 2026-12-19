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

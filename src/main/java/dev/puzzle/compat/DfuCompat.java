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

/** DataFixerUpper 6 -> 8: {@code com.mojang.serialization.DataResult} changed from a class to an interface, so call sites that use {@code invokevirtual} (and subclasses constructed with {@code new})… */
public final class DfuCompat {

    private static final String DATA_RESULT = "com/mojang/serialization/DataResult";

    private DfuCompat() {
    }

    public static boolean appliesTo(String name) {
        return true;
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1).indexOf(DATA_RESULT) < 0) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call && DATA_RESULT.equals(call.owner)) {
                    if ("get".equals(call.name) && "()Lcom/mojang/datafixers/util/Either;".equals(call.desc)) {
                        // DFU 8 removed get(); delegate to the shim that rebuilds the Either view.
                        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC,
                                "dev/puzzle/plus/DfuBridge", "get",
                                "(Lcom/mojang/serialization/DataResult;)Lcom/mojang/datafixers/util/Either;", false));
                        changed = true;
                    } else if (call.getOpcode() == Opcodes.INVOKEVIRTUAL) {
                        call.setOpcode(Opcodes.INVOKEINTERFACE);
                        call.itf = true;
                        changed = true;
                    }
                }
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}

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
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

/** Vanilla logs one ERROR for every modded entity id that has no DataFixer entry ({@code Util.doFetchChoiceType}). */
public final class DataFixerLogCompat {

    private static final String TARGET = "net.minecraft.Util";

    private DataFixerLogCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"doFetchChoiceType".equals(method.name)
                    || !"(Lcom/mojang/datafixers/DSL$TypeReference;Ljava/lang/String;)Lcom/mojang/datafixers/types/Type;"
                    .equals(method.desc)) {
                continue;
            }
            int errorIndex = -1;
            for (int i = 0; i < method.instructions.size(); i++) {
                AbstractInsnNode insn = method.instructions.get(i);
                if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof String text
                        && text.contains("No data fixer registered")) {
                    errorIndex = i;
                    break;
                }
            }
            if (errorIndex < 0) {
                continue;
            }
            TryCatchBlockNode handler = null;
            int handlerIndex = -1;
            for (TryCatchBlockNode block : method.tryCatchBlocks) {
                if (!"java/lang/IllegalArgumentException".equals(block.type)) {
                    continue;
                }
                int index = method.instructions.indexOf(block.handler);
                if (index >= 0 && index <= errorIndex && index > handlerIndex) {
                    handler = block;
                    handlerIndex = index;
                }
            }
            if (handler == null) {
                continue;
            }
            int storeIndex = -1;
            for (int i = handlerIndex + 1; i < errorIndex; i++) {
                if (method.instructions.get(i).getOpcode() == Opcodes.ASTORE) {
                    storeIndex = i;
                    break;
                }
            }
            int returnIndex = -1;
            for (int i = errorIndex; i < method.instructions.size(); i++) {
                if (method.instructions.get(i).getOpcode() == Opcodes.ARETURN) {
                    returnIndex = i;
                    break;
                }
            }
            int loadNullIndex = -1;
            for (int i = returnIndex - 1; i > storeIndex; i--) {
                AbstractInsnNode insn = method.instructions.get(i);
                if (insn.getOpcode() == Opcodes.ALOAD && ((VarInsnNode) insn).var == 2) {
                    loadNullIndex = i;
                    break;
                }
            }
            if (storeIndex < 0 || returnIndex < 0 || loadNullIndex < 0) {
                continue;
            }
            List<AbstractInsnNode> remove = new ArrayList<>();
            for (int i = storeIndex + 1; i < loadNullIndex; i++) {
                AbstractInsnNode insn = method.instructions.get(i);
                if (insn.getOpcode() >= 0) {
                    remove.add(insn);
                }
            }
            for (AbstractInsnNode insn : remove) {
                method.instructions.remove(insn);
            }
            changed = true;
            break;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: silenced missing DataFixer choice logs");
        return writer.toByteArray();
    }
}

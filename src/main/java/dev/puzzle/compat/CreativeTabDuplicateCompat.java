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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** NeoForge lets a tab display generator add the same stack twice (it is skipped), while vanilla throws {@code IllegalStateException: Accidentally adding the same item stack twice}. */
public final class CreativeTabDuplicateCompat {

    private static final String DISPLAY_BUILDER = "net/minecraft/world/item/CreativeModeTab$ItemDisplayBuilder";

    private CreativeTabDuplicateCompat() {
    }

    public static boolean appliesTo(String name) {
        return DISPLAY_BUILDER.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"accept".equals(method.name)
                    || !"(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/CreativeModeTab$TabVisibility;)V"
                            .equals(method.desc)) {
                continue;
            }
            AbstractInsnNode start = null;
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn.getOpcode() == Opcodes.NEW) {
                    org.objectweb.asm.tree.TypeInsnNode type = (org.objectweb.asm.tree.TypeInsnNode) insn;
                    if ("java/lang/IllegalStateException".equals(type.desc)) {
                        start = insn;
                        break;
                    }
                }
            }
            if (start == null) {
                continue;
            }
            AbstractInsnNode end = start;
            while (end != null && end.getOpcode() != Opcodes.ATHROW) {
                end = end.getNext();
            }
            if (end == null) {
                continue;
            }
            AbstractInsnNode after = end.getNext();
            for (AbstractInsnNode insn = start; insn != end; ) {
                AbstractInsnNode next = insn.getNext();
                method.instructions.remove(insn);
                insn = next;
            }
            method.instructions.set(end, new InsnNode(Opcodes.RETURN));
            if (after == null) {
                break;
            }
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }
}

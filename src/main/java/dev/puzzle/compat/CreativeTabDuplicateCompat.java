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

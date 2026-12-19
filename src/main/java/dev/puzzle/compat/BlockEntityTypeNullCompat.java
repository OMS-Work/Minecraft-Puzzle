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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Instrumentation helper (debug only): reports which mod hands {@code BlockEntityType.Builder.of} a null block, because the NPE it raises says nothing about the caller. The array is left untouched. */
public final class BlockEntityTypeNullCompat {

    private static final String OWNER = "net/minecraft/world/level/block/entity/BlockEntityType$Builder";

    public static boolean appliesTo(String name) {
        boolean hit = System.getProperty("puzzle.debug.be") != null
                && OWNER.replace('/', '.').equals(name.replace('/', '.'));
        if (hit) {
            System.out.println("[Puzzle] be-null instrumentation armed for " + name);
        }
        return hit;
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (!"of".equals(method.name)) {
                continue;
            }
            org.objectweb.asm.Type[] args = org.objectweb.asm.Type.getArgumentTypes(method.desc);
            if (args.length != 2 || !args[1].getDescriptor().equals("[Lnet/minecraft/world/level/block/Block;")) {
                continue;
            }
            InsnList list = new InsnList();
            list.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
            list.add(new LdcInsnNode("[Puzzle] BlockEntityType.Builder.of called"));
            list.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/puzzle/compat/BlockEntityTypeNullCompat", "report",
                    "([Lnet/minecraft/world/level/block/Block;Ljava/lang/String;)V", false));
            method.instructions.insert(list);
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            node.accept(writer);
            return writer.toByteArray();
        }
        return bytes;
    }

    public static void report(Object[] blocks, String message) {
        StringBuilder sb = new StringBuilder(message);
        for (Object block : blocks) {
            if (block == null) {
                sb.append(" NULL-block");
            }
        }
        System.out.println(sb);
        new Exception("BlockEntityType.Builder.of caller").printStackTrace(System.out);
    }
}

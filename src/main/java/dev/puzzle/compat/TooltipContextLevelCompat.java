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
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Adds NeoForge {@code getLevel()} to the level-backed TooltipContext implementation. */
public final class TooltipContextLevelCompat {

    private static final String TARGET = "net/minecraft/world/item/Item$TooltipContext$2";

    private TooltipContextLevelCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("getLevel".equals(method.name)) {
                return bytes;
            }
        }
        String field = null;
        for (var f : node.fields) {
            if ("Lnet/minecraft/world/level/Level;".equals(f.desc)) {
                field = f.name;
                break;
            }
        }
        if (field == null) {
            return bytes;
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, "getLevel",
                "()Lnet/minecraft/world/level/Level;", null, null);
        InsnList code = new InsnList();
        code.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 0));
        code.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, field, "Lnet/minecraft/world/level/Level;"));
        code.add(new InsnNode(Opcodes.ARETURN));
        method.instructions = code;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] tooltip context: getLevel on " + field);
        return writer.toByteArray();
    }
}

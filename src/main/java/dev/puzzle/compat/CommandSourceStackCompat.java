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
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;

/**
 * Adds Forge's {@code CommandSourceStack.getUnsidedLevel()} (Forge extension
 * {@code IForgeCommandSourceStack.getUnsidedLevel()}). Vanilla 1.21.1 keeps the private
 * {@code ServerLevel level} field and exposes {@code getLevel()}; the injected method simply
 * returns that field as {@code Level}.
 */
public final class CommandSourceStackCompat {

    private static final String TARGET = "net.minecraft.commands.CommandSourceStack";
    private static final String NAME = "getUnsidedLevel";
    private static final String DESC = "()Lnet/minecraft/world/level/Level;";

    private CommandSourceStackCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode existing : node.methods) {
            if (NAME.equals(existing.name) && DESC.equals(existing.desc)) {
                return bytes; // already present
            }
        }
        FieldNode level = null;
        for (FieldNode field : node.fields) {
            if ("level".equals(field.name) && field.desc.startsWith("L")) {
                level = field;
                break;
            }
        }
        if (level == null) {
            System.out.println("[Puzzle] compat: CommandSourceStack has no level field, getUnsidedLevel skipped");
            return bytes;
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, NAME, DESC, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, level.name, level.desc));
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 1;
        method.maxLocals = 1;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: CommandSourceStack.getUnsidedLevel added");
        return writer.toByteArray();
    }
}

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

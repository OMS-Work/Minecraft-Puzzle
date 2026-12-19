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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Redirects {@code EntityDataSerializers.getSerializedId}/{@code getSerializer} to a bridge that also sees serializers registered in NeoForge's {@code entity_data_serializer} registry (id offset 1000). */
public final class EntityDataSerializerCompat {

    private static final String OWNER = "net/minecraft/network/syncher/EntityDataSerializers";
    private static final String BRIDGE = "net/neoforged/neoforge/common/PuzzleEntityDataSerializers";

    public static boolean appliesTo(String name) {
        return OWNER.replace('/', '.').equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if ((method.access & Opcodes.ACC_STATIC) == 0 || method.instructions == null) {
                continue;
            }
            if ("getSerializedId".equals(method.name) && method.desc.endsWith(")I")) {
                method.instructions.clear();
                method.tryCatchBlocks.clear();
                method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE,
                        "serializedId", "(Lnet/minecraft/network/syncher/EntityDataSerializer;)I", false));
                method.instructions.add(new InsnNode(Opcodes.IRETURN));
                changed = true;
            } else if ("getSerializer".equals(method.name) && method.desc.startsWith("(I)")) {
                method.instructions.clear();
                method.tryCatchBlocks.clear();
                method.instructions.add(new VarInsnNode(Opcodes.ILOAD, 0));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE,
                        "byId", "(I)Lnet/minecraft/network/syncher/EntityDataSerializer;", false));
                method.instructions.add(new InsnNode(Opcodes.ARETURN));
                changed = true;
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

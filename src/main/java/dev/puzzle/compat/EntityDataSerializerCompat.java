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

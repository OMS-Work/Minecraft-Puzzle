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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Registry freezing rejects registries that still hold intrusive holders nobody bound. */
public final class MappedRegistryFreezeCompat {
    private static final String TARGET = "net.minecraft.core.MappedRegistry";
    private static final String FIELD = "unregisteredIntrusiveHolders";

    private MappedRegistryFreezeCompat() {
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
        for (MethodNode method : node.methods) {
            if (!"freeze".equals(method.name) || !"()Lnet/minecraft/core/Registry;".equals(method.desc)) {
                continue;
            }
            InsnList drop = new InsnList();
            drop.add(new VarInsnNode(Opcodes.ALOAD, 0));
            drop.add(new FieldInsnNode(Opcodes.GETFIELD, TARGET.replace('.', '/'), FIELD, "Ljava/util/Map;"));
            drop.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/LateRegistryBridge",
                    "saveIntrusive", "(Ljava/lang/Object;)V", false));
            drop.add(new VarInsnNode(Opcodes.ALOAD, 0));
            drop.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ACONST_NULL));
            drop.add(new FieldInsnNode(Opcodes.PUTFIELD, TARGET.replace('.', '/'), FIELD, "Ljava/util/Map;"));
            method.instructions.insert(drop);
            break;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
}

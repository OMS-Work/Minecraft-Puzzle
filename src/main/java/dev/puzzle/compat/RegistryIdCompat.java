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

/** Adds Fabric API's {@code Registry.fabric_getId()} used by fabric-tag-api's mixins. */
public final class RegistryIdCompat {
    private static final String TARGET = "net/minecraft/core/Registry";
    private static final String MAPPED = "net/minecraft/core/MappedRegistry";
    private static final String DESC = "()Lnet/minecraft/resources/ResourceLocation;";

    private RegistryIdCompat() {
    }

    public static boolean appliesTo(String name) {
        String n = name.replace('.', '/');
        return TARGET.equals(n) || MAPPED.equals(n);
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.methods.stream().anyMatch(m -> "fabric_getId".equals(m.name) && DESC.equals(m.desc))) {
            return bytes;
        }
        boolean isInterface = (node.access & Opcodes.ACC_INTERFACE) != 0;
        MethodNode method = new MethodNode(isInterface ? (Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT)
                : Opcodes.ACC_PUBLIC, "fabric_getId", DESC, null, null);
        if (!isInterface) {
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, MAPPED, "key",
                    "()Lnet/minecraft/resources/ResourceKey;", false));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/resources/ResourceKey",
                    "location", "()Lnet/minecraft/resources/ResourceLocation;", false));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
        }
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Registry.fabric_getId added");
        return writer.toByteArray();
    }
}

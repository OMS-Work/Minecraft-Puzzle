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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** NeoForge's data maps expose {@code Holder#getData(DataMapType)}. */
public final class HolderDataMapCompat {

    private static final String TARGET = "net/minecraft/core/Holder";
    private static final String METHOD = "getData";
    private static final String DESC = "(Lnet/neoforged/neoforge/registries/datamaps/DataMapType;)Ljava/lang/Object;";

    private HolderDataMapCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (METHOD.equals(method.name) && DESC.equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, METHOD, DESC,
                "()Lnet/neoforged/neoforge/registries/datamaps/DataMapType;", null);
        method.access = Opcodes.ACC_PUBLIC;
        InsnList body = new InsnList();
        body.add(new InsnNode(Opcodes.ACONST_NULL));
        body.add(new InsnNode(Opcodes.ARETURN));
        method.instructions.add(body);
        method.maxStack = 1;
        method.maxLocals = 2;
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Holder.getData(DataMapType) added");
        return writer.toByteArray();
    }
}

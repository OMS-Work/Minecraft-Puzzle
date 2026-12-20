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
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Saved data created through NeoForge's two-argument {@code SavedData.Factory} carries a null {@code DataFixTypes}; vanilla's {@code DimensionDataStorage.readTagFromDisk} would call {@code… */
public final class DimensionDataStorageCompat {
    private static final String TARGET = "net/minecraft/world/level/storage/DimensionDataStorage";
    private static final String UPDATE_DESC = "(Lcom/mojang/datafixers/DataFixer;Lnet/minecraft/nbt/CompoundTag;II)Lnet/minecraft/nbt/CompoundTag;";

    private DimensionDataStorageCompat() {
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
        boolean patched = false;
        for (MethodNode method : node.methods) {
            if (!"readTagFromDisk".equals(method.name)) {
                continue;
            }
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call
                        && "net/minecraft/util/datafix/DataFixTypes".equals(call.owner)
                        && "update".equals(call.name)
                        && UPDATE_DESC.equals(call.desc)) {
                    MethodInsnNode replacement = new MethodInsnNode(Opcodes.INVOKESTATIC,
                            "dev/puzzle/bridge/SavedDataFixBridge", "update",
                            "(Lnet/minecraft/util/datafix/DataFixTypes;" + UPDATE_DESC.substring(1), false);
                    method.instructions.set(insn, replacement);
                    patched = true;
                }
            }
        }
        if (!patched) {
            return bytes;
        }
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(cw);
        System.out.println("[Puzzle] compat: SavedData DataFixTypes null guard installed in DimensionDataStorage");
        return cw.toByteArray();
    }
}

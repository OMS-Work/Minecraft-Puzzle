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

/** Adds NeoForge's ChunkHolder.currentlyLoading field expected by Lithium's chunk-load trick mixin. */
public final class ChunkHolderCompat {

    private static final String OWNER = "net/minecraft/server/level/ChunkHolder";
    private static final String FIELD = "currentlyLoading";
    private static final String DESC = "Lnet/minecraft/world/level/chunk/LevelChunk;";

    private ChunkHolderCompat() {
    }

    public static boolean appliesTo(String name) {
        return OWNER.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (FieldNode field : node.fields) {
            if (FIELD.equals(field.name) && DESC.equals(field.desc)) {
                return bytes;
            }
        }
        node.visitField(Opcodes.ACC_PUBLIC, FIELD, DESC, null, null).visitEnd();
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: added ChunkHolder.currentlyLoading");
        return writer.toByteArray();
    }
}
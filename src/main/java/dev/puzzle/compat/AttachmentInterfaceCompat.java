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

import java.util.ArrayList;
import java.util.List;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/** Adds NeoForge's attachment capability interface to the vanilla roots that own the data. */
public final class AttachmentInterfaceCompat {

    private static final String HOLDER = "net/neoforged/neoforge/attachment/IAttachmentHolder";
    private static final String FABRIC_TARGET = "net/fabricmc/fabric/api/attachment/v1/AttachmentTarget";

    private AttachmentInterfaceCompat() {
    }

    public static boolean appliesTo(String name) {
        String internal = name.replace('.', '/');
        return "net/minecraft/world/entity/Entity".equals(internal)
                || "net/minecraft/world/level/block/entity/BlockEntity".equals(internal)
                || "net/minecraft/world/level/Level".equals(internal)
                || "net/minecraft/world/level/chunk/ChunkAccess".equals(internal)
                || "net/minecraft/world/level/chunk/LevelChunk".equals(internal);
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        List<String> interfaces = node.interfaces == null ? new ArrayList<>() : new ArrayList<>(node.interfaces);
        boolean changed = false;
        if (!interfaces.contains(HOLDER)) {
            interfaces.add(HOLDER);
            changed = true;
        }
        if (loader.getResource(FABRIC_TARGET + ".class") != null && !interfaces.contains(FABRIC_TARGET)) {
            interfaces.add(FABRIC_TARGET);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        node.interfaces = interfaces;
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] attachment interface added to " + node.name);
        return writer.toByteArray();
    }
}

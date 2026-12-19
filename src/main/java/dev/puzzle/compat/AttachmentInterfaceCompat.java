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

import java.util.ArrayList;
import java.util.List;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

/** Adds NeoForge's attachment capability interface to the vanilla roots that own the data. */
public final class AttachmentInterfaceCompat {

    private static final String HOLDER = "net/neoforged/neoforge/attachment/IAttachmentHolder";

    private AttachmentInterfaceCompat() {
    }

    public static boolean appliesTo(String name) {
        String internal = name.replace('.', '/');
        return "net/minecraft/world/entity/Entity".equals(internal)
                || "net/minecraft/world/level/block/entity/BlockEntity".equals(internal)
                || "net/minecraft/world/level/Level".equals(internal)
                || "net/minecraft/world/level/chunk/LevelChunk".equals(internal);
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        List<String> interfaces = node.interfaces == null ? new ArrayList<>() : new ArrayList<>(node.interfaces);
        if (interfaces.contains(HOLDER)) {
            return bytes;
        }
        interfaces.add(HOLDER);
        node.interfaces = interfaces;
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] attachment interface added to " + node.name);
        return writer.toByteArray();
    }
}

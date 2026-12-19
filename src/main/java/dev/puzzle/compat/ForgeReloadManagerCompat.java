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
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Attaches the Forge server-side reload listener collector to the first
 * {@code ReloadableResourceManager} that is created (the dedicated server's
 * {@code ReloadableServerResources} manager), mirroring the NeoForge {@code ClientReloadListeners}
 * hook installed by {@link ReloadManagerCompat}.
 */
public final class ForgeReloadManagerCompat {

    private static final String TARGET = "net/minecraft/server/packs/resources/ReloadableResourceManager";
    private static final String COLLECTOR = "net/minecraftforge/impl/ForgeReloadListeners";

    private ForgeReloadManagerCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        int patched = 0;
        for (MethodNode method : node.methods) {
            if (!"<init>".equals(method.name)) {
                continue;
            }
            // At the end of the constructor: the listener list field has been initialised by then,
            // and the collector seeds it itself if it is still null.
            var insns = method.instructions;
            var cursor = insns.getFirst();
            while (cursor != null) {
                if (cursor.getOpcode() == Opcodes.RETURN) {
                    InsnList hook = new InsnList();
                    hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, COLLECTOR, "attach",
                            "(Lnet/minecraft/server/packs/resources/ResourceManager;)V", false));
                    insns.insertBefore(cursor, hook);
                    patched++;
                    break;
                }
                cursor = cursor.getNext();
            }
        }
        if (patched == 0) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: forge reload manager hook installed");
        return writer.toByteArray();
    }
}

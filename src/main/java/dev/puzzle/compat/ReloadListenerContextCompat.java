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
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** NeoForge makes vanilla's {@code SimplePreparableReloadListener} extend {@code ContextAwareReloadListener} so mod listeners (e.g. */
public final class ReloadListenerContextCompat {

    private static final String TARGET = "net.minecraft.server.packs.resources.SimplePreparableReloadListener";
    private static final String NEW_SUPER = "net/neoforged/neoforge/resource/ContextAwareReloadListener";

    private ReloadListenerContextCompat() {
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
        if (NEW_SUPER.equals(node.superName)) {
            return bytes;
        }
        node.superName = NEW_SUPER;
        for (org.objectweb.asm.tree.MethodNode method : node.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call
                        && call.getOpcode() == Opcodes.INVOKESPECIAL
                        && "java/lang/Object".equals(call.owner)
                        && "<init>".equals(call.name)) {
                    call.owner = NEW_SUPER;
                }
            }
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: SimplePreparableReloadListener now extends ContextAwareReloadListener");
        return writer.toByteArray();
    }
}

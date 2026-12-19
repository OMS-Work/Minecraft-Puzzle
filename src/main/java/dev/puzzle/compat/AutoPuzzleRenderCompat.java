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

/** Draws the AUTO Puzzle route while the debug renderer runs (matrices are already set there). */
public final class AutoPuzzleRenderCompat {

    private static final String TARGET = "net/minecraft/client/renderer/debug/DebugRenderer";
    private static final String RENDERER = "net/neoforged/neoforge/client/autopuzzle/AutoPuzzleRenderer";

    private AutoPuzzleRenderCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"render".equals(method.name) || !method.desc.endsWith(")V")) {
                continue;
            }
            if (method.instructions == null || method.instructions.size() == 0) {
                continue;
            }
            org.objectweb.asm.tree.AbstractInsnNode last = method.instructions.getLast();
            while (last != null && last.getOpcode() != Opcodes.RETURN) {
                last = last.getPrevious();
            }
            if (last == null) {
                continue;
            }
            InsnList call = new InsnList();
            call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RENDERER, "render", "()V", false));
            method.instructions.insertBefore(last, call);
            changed = true;
        }
        if (!changed) {
            System.out.println("[Puzzle] autopuzzle render patch: no DebugRenderer.render");
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] autopuzzle render patch: installed (debug renderer)");
        return writer.toByteArray();
    }
}

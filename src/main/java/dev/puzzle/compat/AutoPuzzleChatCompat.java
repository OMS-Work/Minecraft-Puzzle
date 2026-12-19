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
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Routes chat lines that start with {@code %} into AUTO Puzzle before they reach the server, so instructions work in single player and on any server without a plugin. */
public final class AutoPuzzleChatCompat {

    private static final String BRIDGE = "net/neoforged/neoforge/client/autopuzzle/AutoPuzzleBridge";

    private AutoPuzzleChatCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.client.multiplayer.ClientPacketListener".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!appliesTo(name)) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"sendChat".equals(method.name) || !"(Ljava/lang/String;)V".equals(method.desc)) {
                continue;
            }
            LabelNode cont = new LabelNode();
            InsnList prefix = new InsnList();
            prefix.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.ALOAD, 1));
            prefix.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BRIDGE, "intercept",
                    "(Ljava/lang/String;)Z", false));
            prefix.add(new JumpInsnNode(Opcodes.IFEQ, cont));
            prefix.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
            prefix.add(cont);
            method.instructions.insert(prefix);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        return writer.toByteArray();
    }
}

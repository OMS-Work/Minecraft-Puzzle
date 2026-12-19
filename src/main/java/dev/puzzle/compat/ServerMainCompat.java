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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Compatibility patch for Fabric-launcher oriented mixins (e.g. owo-lib): they inject at an {@code INVOKE startServer(File, Object)} inside {@code net.minecraft.server.Main.main} which the direct… */
public final class ServerMainCompat {

    private ServerMainCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.server.Main".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"net.minecraft.server.Main".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"main".equals(method.name) || !"([Ljava/lang/String;)V".equals(method.desc)) {
                continue;
            }
            InsnList bridge = new InsnList();
            bridge.add(new InsnNode(Opcodes.ACONST_NULL));
            bridge.add(new InsnNode(Opcodes.ACONST_NULL));
            bridge.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                    "dev/puzzle/compat/ServerMainBridge", "startServer",
                    "(Ljava/io/File;Ljava/lang/Object;)V", false));
            method.instructions.insert(bridge);
            method.maxStack = Math.max(2, method.maxStack + 2);
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: inserted startServer call site in net.minecraft.server.Main");
        return writer.toByteArray();
    }
}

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
import org.objectweb.asm.tree.FieldNode;

/** Moonlight and others read CreativeModeTabs' private static keys directly. */
public final class CreativeTabsCompat {

    private CreativeTabsCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.world.item.CreativeModeTabs".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"net.minecraft.world.item.CreativeModeTabs".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (org.objectweb.asm.tree.MethodNode method : node.methods) {
            if ("validate".equals(method.name) && "()V".equals(method.desc)) {
                method.instructions.clear();
                method.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
                method.tryCatchBlocks.clear();
                method.localVariables = null;
                changed = true;
                System.out.println("[Puzzle] compat: CreativeModeTabs.validate() relaxed");
            }
        }
        for (FieldNode field : node.fields) {
            if ((field.access & Opcodes.ACC_PRIVATE) != 0) {
                field.access = (field.access & ~Opcodes.ACC_PRIVATE) | Opcodes.ACC_PUBLIC;
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: made CreativeModeTabs fields public");
        return writer.toByteArray();
    }
}

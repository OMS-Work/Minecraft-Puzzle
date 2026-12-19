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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;

/** Keeps a creative tab whose icon entry was never registered from crashing the creative screen. */
public final class CreativeTabIconCompat {

    private static final String TAB = "net/minecraft/world/item/CreativeModeTab";
    private static final String STACK = "net/minecraft/world/item/ItemStack";
    private static final String ICON_DESC = "()L" + STACK + ";";

    private CreativeTabIconCompat() {
    }

    public static boolean appliesTo(String name) {
        return TAB.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"getIconItem".equals(method.name) || !ICON_DESC.equals(method.desc)) {
                continue;
            }
            LabelNode start = new LabelNode();
            LabelNode end = new LabelNode();
            LabelNode handler = new LabelNode();
            method.instructions.insert(start);
            method.instructions.add(end);
            method.instructions.add(handler);
            method.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, STACK, "EMPTY",
                    "L" + STACK + ";"));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
            method.tryCatchBlocks.add(
                    new TryCatchBlockNode(start, end, handler, "java/lang/Throwable"));
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String type1, String type2) {
                return "java/lang/Object";
            }
        };
        node.accept(writer);
        return writer.toByteArray();
    }
}

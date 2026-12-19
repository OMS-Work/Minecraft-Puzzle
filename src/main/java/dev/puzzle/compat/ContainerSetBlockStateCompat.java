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
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** NeoForge overrides {@code setBlockState} in container block entities so an inventory view can drop its cached item handler when the chest changes facing or type. */
public final class ContainerSetBlockStateCompat {

    private static final String[] TARGETS = {
            "net/minecraft/world/level/block/entity/ChestBlockEntity"
    };
    private static final String BLOCK_STATE = "net/minecraft/world/level/block/state/BlockState";
    private static final String DESC = "(L" + BLOCK_STATE + ";)V";
    private static final String BASE = "net/minecraft/world/level/block/entity/BlockEntity";

    private ContainerSetBlockStateCompat() {
    }

    public static boolean appliesTo(String name) {
        String normalized = name.replace('.', '/');
        for (String target : TARGETS) {
            if (target.equals(normalized)) {
                return true;
            }
        }
        return false;
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if ("setBlockState".equals(method.name) && DESC.equals(method.desc)) {
                return bytes;
            }
        }
        MethodNode override = new MethodNode(Opcodes.ACC_PUBLIC, "setBlockState", DESC, null, null);
        override.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        override.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        override.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, BASE, "setBlockState", DESC, false));
        override.instructions.add(new InsnNode(Opcodes.RETURN));
        override.maxStack = 2;
        override.maxLocals = 2;
        node.methods.add(override);
        ClassWriter writer = new FrameSafeWriter(bytes, loader);
        node.accept(writer);
        System.out.println("[Puzzle] compat: " + name + ".setBlockState override restored");
        return writer.toByteArray();
    }
}

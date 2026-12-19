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
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Resolves Block.builtInRegistryHolder() through the registry and binds the key when needed. */
public final class BlockHolderCompat {

    private BlockHolderCompat() {
    }

    public static boolean appliesTo(String name) {
        return "net.minecraft.world.level.block.Block".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        if (!"net.minecraft.world.level.block.Block".equals(name.replace('/', '.'))) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if ("builtInRegistryHolder".equals(method.name)
                    && method.desc.equals("()Lnet/minecraft/core/Holder$Reference;")) {
                method.instructions.clear();
                method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                        "dev/puzzle/compat/BlockHolderBridge", "holder",
                        "(Ljava/lang/Object;)Ljava/lang/Object;", false));
                method.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST,
                        "net/minecraft/core/Holder$Reference"));
                method.instructions.add(new InsnNode(Opcodes.ARETURN));
                method.tryCatchBlocks.clear();
                method.localVariables = null;
                changed = true;
            }
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Block holder resolved through registry");
        return writer.toByteArray();
    }
}

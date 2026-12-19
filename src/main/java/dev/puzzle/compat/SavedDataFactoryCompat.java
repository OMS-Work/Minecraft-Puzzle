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

/** NeoForge adds a two-argument {@code SavedData.Factory(Supplier, BiFunction)} constructor that forwards to the vanilla three-argument constructor with {@code DataFixTypes} unset. */
public final class SavedDataFactoryCompat {

    private static final String TARGET = "net.minecraft.world.level.saveddata.SavedData$Factory";
    private static final String TARGET_INTERNAL = "net/minecraft/world/level/saveddata/SavedData$Factory";
    private static final String DESC = "(Ljava/util/function/Supplier;Ljava/util/function/BiFunction;)V";

    private SavedDataFactoryCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode m : node.methods) {
            if ("<init>".equals(m.name) && DESC.equals(m.desc)) {
                return bytes;
            }
        }
        MethodNode ctor = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", DESC, null, null);
        ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        ctor.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        ctor.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        ctor.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, TARGET_INTERNAL, "<init>",
                "(Ljava/util/function/Supplier;Ljava/util/function/BiFunction;Lnet/minecraft/util/datafix/DataFixTypes;)V",
                false));
        ctor.instructions.add(new InsnNode(Opcodes.RETURN));
        ctor.maxLocals = 3;
        ctor.maxStack = 4;
        node.methods.add(ctor);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: SavedData.Factory two-argument constructor added");
        return writer.toByteArray();
    }
}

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
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Registry freezing rejects registries that still hold intrusive holders nobody bound. */
public final class MappedRegistryFreezeCompat {
    private static final String TARGET = "net.minecraft.core.MappedRegistry";
    private static final String FIELD = "unregisteredIntrusiveHolders";

    private MappedRegistryFreezeCompat() {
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
        for (MethodNode method : node.methods) {
            if (!"freeze".equals(method.name) || !"()Lnet/minecraft/core/Registry;".equals(method.desc)) {
                continue;
            }
            InsnList drop = new InsnList();
            drop.add(new VarInsnNode(Opcodes.ALOAD, 0));
            drop.add(new FieldInsnNode(Opcodes.GETFIELD, TARGET.replace('.', '/'), FIELD, "Ljava/util/Map;"));
            drop.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "dev/puzzle/compat/LateRegistryBridge",
                    "saveIntrusive", "(Ljava/lang/Object;)V", false));
            drop.add(new VarInsnNode(Opcodes.ALOAD, 0));
            drop.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ACONST_NULL));
            drop.add(new FieldInsnNode(Opcodes.PUTFIELD, TARGET.replace('.', '/'), FIELD, "Ljava/util/Map;"));
            method.instructions.insert(drop);
            break;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
}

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
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Vanilla {@code EntityType.Builder.build(String)} feeds its id into the datafixer registry, and {@code NamespacedSchema.ensureNamespaced} dereferences it unconditionally. */
public final class NamespacedSchemaCompat {
    private static final String TARGET = "net.minecraft.util.datafix.schemas.NamespacedSchema";

    private NamespacedSchemaCompat() {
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
        boolean changed = false;
        for (MethodNode method : node.methods) {
            if (!"ensureNamespaced".equals(method.name) || !"(Ljava/lang/String;)Ljava/lang/String;".equals(method.desc)) {
                continue;
            }
            LabelNode present = new LabelNode();
            org.objectweb.asm.tree.InsnList guard = new org.objectweb.asm.tree.InsnList();
            guard.add(new VarInsnNode(Opcodes.ALOAD, 0));
            guard.add(new JumpInsnNode(Opcodes.IFNONNULL, present));
            guard.add(new LdcInsnNode("puzzle:unknown"));
            guard.add(new InsnNode(Opcodes.ARETURN));
            guard.add(present);
            method.instructions.insert(guard);
            method.maxStack = Math.max(method.maxStack, 2);
            changed = true;
            break;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = frameWriter();
        node.accept(writer);
        System.out.println("[Puzzle] compat: NamespacedSchema null-guard");
        return writer.toByteArray();
    }

    private static ClassWriter frameWriter() {
        return new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String left, String right) {
                return "java/lang/Object";
            }
        };
    }
}

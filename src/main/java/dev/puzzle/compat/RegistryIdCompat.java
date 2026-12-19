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

/** Adds Fabric API's {@code Registry.fabric_getId()} used by fabric-tag-api's mixins. */
public final class RegistryIdCompat {
    private static final String TARGET = "net/minecraft/core/Registry";
    private static final String MAPPED = "net/minecraft/core/MappedRegistry";
    private static final String DESC = "()Lnet/minecraft/resources/ResourceLocation;";

    private RegistryIdCompat() {
    }

    public static boolean appliesTo(String name) {
        String n = name.replace('.', '/');
        return TARGET.equals(n) || MAPPED.equals(n);
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.methods.stream().anyMatch(m -> "fabric_getId".equals(m.name) && DESC.equals(m.desc))) {
            return bytes;
        }
        boolean isInterface = (node.access & Opcodes.ACC_INTERFACE) != 0;
        MethodNode method = new MethodNode(isInterface ? (Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT)
                : Opcodes.ACC_PUBLIC, "fabric_getId", DESC, null, null);
        if (!isInterface) {
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, MAPPED, "key",
                    "()Lnet/minecraft/resources/ResourceKey;", false));
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/resources/ResourceKey",
                    "location", "()Lnet/minecraft/resources/ResourceLocation;", false));
            method.instructions.add(new InsnNode(Opcodes.ARETURN));
        }
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: Registry.fabric_getId added");
        return writer.toByteArray();
    }
}

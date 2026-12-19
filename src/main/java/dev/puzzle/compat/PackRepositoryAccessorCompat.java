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
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** PuzzlesLib's Fabric variant declares a Mixin accessor interface {@code fuzs.puzzleslib.fabric.mixin.accessor.PackRepositoryFabricAccessor} with {@code puzzleslib$getSources}/{@code… */
public final class PackRepositoryAccessorCompat {

    private static final String TARGET = "net.minecraft.server.packs.repository.PackRepository";
    private static final String INTERNAL = "net/minecraft/server/packs/repository/PackRepository";
    private static final String ACCESSOR = "fuzs/puzzleslib/fabric/mixin/accessor/PackRepositoryFabricAccessor";
    private static final String SET_DESC = "(Ljava/util/Set;)V";
    private static final String SOURCES_DESC = "Ljava/util/Set;";

    private PackRepositoryAccessorCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!TARGET.equals(name.replace('/', '.'))) {
            return bytes;
        }
        // Only graft the PuzzlesLib accessor interface when PuzzlesLib is actually present; otherwise defining PackRepository would fail with NoClassDefFoundError.
        if (loader == null || loader.getResource(ACCESSOR + ".class") == null) {
            return bytes;
        }
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;

        if (node.interfaces == null) {
            node.interfaces = new java.util.ArrayList<>();
        }
        if (!node.interfaces.contains(ACCESSOR)) {
            node.interfaces.add(ACCESSOR);
            changed = true;
        }

        FieldNode sources = null;
        for (FieldNode field : node.fields) {
            if ("sources".equals(field.name) && SOURCES_DESC.equals(field.desc)) {
                sources = field;
                break;
            }
        }
        if (sources == null) {
            return bytes;
        }
        if ((sources.access & Opcodes.ACC_FINAL) != 0) {
            sources.access &= ~Opcodes.ACC_FINAL;
            changed = true;
        }

        if (!hasMethod(node, "puzzleslib$getSources", "()" + SOURCES_DESC)) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "puzzleslib$getSources",
                    "()" + SOURCES_DESC, null, null);
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, INTERNAL, "sources", SOURCES_DESC));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            m.maxStack = 1;
            m.maxLocals = 1;
            node.methods.add(m);
            changed = true;
        }

        if (!hasMethod(node, "puzzleslib$setSources", SET_DESC)) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "puzzleslib$setSources",
                    SET_DESC, null, null);
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
            m.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, INTERNAL, "sources", SOURCES_DESC));
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            m.maxStack = 2;
            m.maxLocals = 2;
            node.methods.add(m);
            changed = true;
        }

        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        System.out.println("[Puzzle] compat: PackRepository implements PackRepositoryFabricAccessor");
        return writer.toByteArray();
    }

    private static boolean hasMethod(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (name.equals(method.name) && desc.equals(method.desc)) {
                return true;
            }
        }
        return false;
    }
}

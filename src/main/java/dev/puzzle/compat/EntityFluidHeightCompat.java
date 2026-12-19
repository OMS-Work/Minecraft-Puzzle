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

/** Adds NeoForge's per-fluid-type heights to {@code Entity}: {@code setFluidTypeHeight(FluidType,double)}, {@code getFluidTypeHeight(FluidType)}, {@code isInFluidType(FluidType)} and {@code… */
public final class EntityFluidHeightCompat {
    private static final String TARGET = "net/minecraft/world/entity/Entity";
    private static final String FLUID_TYPE = "Lnet/neoforged/neoforge/fluids/FluidType;";
    private static final String HELPER = "net/neoforged/neoforge/fluids/FluidHeightHelper";

    private EntityFluidHeightCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('.', '/'));
    }

    public static byte[] patch(String name, byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        boolean changed = false;
        changed |= add(node, "setFluidTypeHeight", "(Lnet/neoforged/neoforge/fluids/FluidType;D)V",
                new int[]{Opcodes.ALOAD, Opcodes.ALOAD, Opcodes.DLOAD},
                "(Lnet/minecraft/world/entity/Entity;" + FLUID_TYPE + "D)V",
                new InsnNode(Opcodes.RETURN));
        changed |= add(node, "getFluidTypeHeight", "(" + FLUID_TYPE + ")D",
                new int[]{Opcodes.ALOAD, Opcodes.ALOAD},
                "(Lnet/minecraft/world/entity/Entity;" + FLUID_TYPE + ")D",
                new InsnNode(Opcodes.DRETURN));
        changed |= add(node, "isInFluidType", "(" + FLUID_TYPE + ")Z",
                new int[]{Opcodes.ALOAD, Opcodes.ALOAD},
                "(Lnet/minecraft/world/entity/Entity;" + FLUID_TYPE + ")Z",
                new InsnNode(Opcodes.IRETURN));
        changed |= add(node, "isInFluidType", "()Z",
                new int[]{Opcodes.ALOAD},
                "(Lnet/minecraft/world/entity/Entity;)Z",
                new InsnNode(Opcodes.IRETURN));
        // NeoForge renames vanilla's no-arg fluid push to updateFluidHeightAndDoFluidPushing; some mods @Overwrite it. Vanilla 1.21.1 has no such method, so add a delegating stub.
        boolean hasPush = node.methods.stream().anyMatch(m -> "updateFluidHeightAndDoFluidPushing".equals(m.name) && "()V".equals(m.desc));
        if (!hasPush) {
            MethodNode push = new MethodNode(Opcodes.ACC_PRIVATE, "updateFluidHeightAndDoFluidPushing", "()V", null, null);
            push.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            push.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/entity/Entity",
                    "updateInWaterStateAndDoFluidPushing", "()Z", false));
            push.instructions.add(new InsnNode(Opcodes.POP));
            push.instructions.add(new InsnNode(Opcodes.RETURN));
            node.methods.add(push);
            changed = true;
        }
        boolean hasEyes = node.fields.stream().anyMatch(f -> "forgeFluidTypeOnEyes".equals(f.name));
        if (!hasEyes) {
            node.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PRIVATE, "forgeFluidTypeOnEyes", FLUID_TYPE, null, null));
            changed = true;
        }
        if (!changed) {
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: entity fluid type heights added");
        if (System.getProperty("puzzle.debug.entities.dump") != null) {
            try { java.nio.file.Files.write(java.nio.file.Path.of("/tmp/entity_patched.class"), writer.toByteArray()); } catch (Throwable ignored) { }
        }
        return writer.toByteArray();
    }

    private static boolean add(ClassNode node, String name, String desc, int[] loads, String helperDesc,
                               InsnNode returnInsn) {
        for (MethodNode method : node.methods) {
            if (method.name.equals(name) && method.desc.equals(desc)) {
                return false;
            }
        }
        boolean isVoid = returnInsn.getOpcode() == Opcodes.RETURN;
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int slot = 1;
        for (int i = 1; i < loads.length; i++) {
            method.instructions.add(new VarInsnNode(loads[i], slot));
            slot += loads[i] == Opcodes.DLOAD ? 2 : 1;
        }
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, name, helperDesc, false));
        method.instructions.add(returnInsn);
        if (isVoid) {
            // The static helper already consumed this; nothing else to do.
        }
        node.methods.add(method);
        return true;
    }
}

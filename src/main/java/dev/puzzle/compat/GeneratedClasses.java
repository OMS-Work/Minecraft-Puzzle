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

import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Generates small glue classes that only need to satisfy a linkage contract. */
public final class GeneratedClasses {

    private GeneratedClasses() {
    }

    public static byte[] generate(String internalName) {
        if ("net/minecraft/world/level/biome/BiomeSpecialEffects$GrassColorModifier$ColorModifier"
                .equals(internalName)) {
            return buildGrassColorModifier(internalName);
        }
        if ("net/neoforged/neoforge/event/BuildCreativeModeTabContentsEvent".equals(internalName)) {
            return buildCreativeTabEvent(internalName);
        }
        if (!"net/blay09/mods/balm/neoforge/NeoForgeLoadContext".equals(internalName)) {
            return null;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, internalName, null,
                "net/blay09/mods/balm/api/EmptyLoadContext",
                new String[]{"net/blay09/mods/balm/api/BalmRuntimeLoadContext"});
        writer.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "eventBus",
                "Lnet/neoforged/bus/api/IEventBus;", null, null).visitEnd();
        MethodVisitor ctor = writer.visitMethod(Opcodes.ACC_PUBLIC, "<init>",
                "(Lnet/neoforged/bus/api/IEventBus;)V", null, null);
        ctor.visitCode();
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, "net/blay09/mods/balm/api/EmptyLoadContext",
                "<init>", "()V", false);
        ctor.visitVarInsn(Opcodes.ALOAD, 0);
        ctor.visitVarInsn(Opcodes.ALOAD, 1);
        ctor.visitFieldInsn(Opcodes.PUTFIELD, internalName, "eventBus",
                "Lnet/neoforged/bus/api/IEventBus;");
        ctor.visitInsn(Opcodes.RETURN);
        ctor.visitMaxs(0, 0);
        ctor.visitEnd();
        MethodVisitor getter = writer.visitMethod(Opcodes.ACC_PUBLIC, "getEventBus",
                "()Lnet/neoforged/bus/api/IEventBus;", null, null);
        getter.visitCode();
        getter.visitVarInsn(Opcodes.ALOAD, 0);
        getter.visitFieldInsn(Opcodes.GETFIELD, internalName, "eventBus",
                "Lnet/neoforged/bus/api/IEventBus;");
        getter.visitInsn(Opcodes.ARETURN);
        getter.visitMaxs(0, 0);
        getter.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static byte[] buildGrassColorModifier(String name) {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT,
                name, null, "java/lang/Object", null);
        writer.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "modifyGrassColor",
                "(DDI)I", null, null).visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }

    private static byte[] buildCreativeTabEvent(String name) {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        writer.visit(Opcodes.V21, Opcodes.ACC_PUBLIC, name, null,
                "net/neoforged/bus/api/Event", null);
        for (String desc : new String[]{
                "(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/CreativeModeTab$TabVisibility;)V",
                "(Lnet/minecraft/world/item/ItemStack;)V"}) {
            MethodVisitor accept = writer.visitMethod(Opcodes.ACC_PUBLIC, "accept", desc, null, null);
            accept.visitCode();
            accept.visitInsn(Opcodes.RETURN);
            accept.visitMaxs(0, 0);
            accept.visitEnd();
        }
        MethodVisitor permissions = writer.visitMethod(Opcodes.ACC_PUBLIC, "hasPermissions", "()Z", null, null);
        permissions.visitCode();
        permissions.visitInsn(Opcodes.ICONST_1);
        permissions.visitInsn(Opcodes.IRETURN);
        permissions.visitMaxs(0, 0);
        permissions.visitEnd();
        writer.visitEnd();
        return writer.toByteArray();
    }
}

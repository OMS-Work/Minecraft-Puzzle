/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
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

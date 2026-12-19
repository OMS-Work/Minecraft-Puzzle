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
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.lang.reflect.Field;

/** Cardinal Components' container is normally created by a mixin injected into the target's constructor. */
public final class CcaContainerCompat {

    private static boolean unavailable;

    public static boolean appliesTo(String name) {
        return "org.ladysnake.cca.api.v3.component.ComponentKey".equals(name.replace('/', '.'));
    }

    public static byte[] patch(String className, byte[] input) {
        ClassReader reader = new ClassReader(input);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor inner = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!("get".equals(name) || "getNullable".equals(name)) || !descriptor.startsWith("(Ljava/lang/Object;)")) {
                    return inner;
                }
                return new MethodVisitor(Opcodes.ASM9, inner) {
                    @Override
                    public void visitCode() {
                        super.visitCode();
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitMethodInsn(Opcodes.INVOKESTATIC,
                                "dev/puzzle/compat/CcaContainerCompat", "ensure",
                                "(Ljava/lang/Object;)V", false);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }

    public static void ensure(Object target) {
        if (target == null || unavailable) {
            return;
        }
        try {
            Class<?> providerType = Class.forName(
                    "org.ladysnake.cca.api.v3.component.ComponentProvider", false, target.getClass().getClassLoader());
            if (!providerType.isInstance(target)) {
                return;
            }
            Object container = providerType.getMethod("getComponentContainer").invoke(target);
            if (container != null) {
                return;
            }
            Class<?> entityType = Class.forName("net.minecraft.world.entity.Entity", false,
                    target.getClass().getClassLoader());
            if (!entityType.isInstance(target)) {
                return;
            }
            Class<?> internals = Class.forName(
                    "org.ladysnake.cca.internal.entity.CardinalEntityInternals", true,
                    target.getClass().getClassLoader());
            Object created = internals.getMethod("createEntityComponentContainer", entityType)
                    .invoke(null, target);
            if (created == null) {
                return;
            }
            Class<?> containerType = Class.forName(
                    "org.ladysnake.cca.api.v3.component.ComponentContainer", false,
                    target.getClass().getClassLoader());
            for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
                for (Field field : type.getDeclaredFields()) {
                    if (containerType.isAssignableFrom(field.getType())) {
                        field.setAccessible(true);
                        field.set(target, created);
                        return;
                    }
                }
            }
        } catch (Throwable failure) {
            if (!unavailable) {
                unavailable = true;
                System.out.println("[Puzzle] cca container bootstrap unavailable: " + failure);
            }
        }
    }
}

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
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** Minecraft 1.21 removed {@code CriteriaTriggers.register(CriterionTrigger)}; mods built for 1.20.1 still call it while initialising their criteria. */
public final class CriteriaTriggersCompat {

    private static final String TARGET = "net.minecraft.advancements.CriteriaTriggers";
    private static final String SELF = "dev/puzzle/compat/CriteriaTriggersCompat";
    private static final String DESCRIPTOR =
            "(Lnet/minecraft/advancements/CriterionTrigger;)Lnet/minecraft/advancements/CriterionTrigger;";

    private static volatile ClassLoader gameLoader;

    private CriteriaTriggersCompat() {
    }

    public static boolean appliesTo(String name) {
        return TARGET.equals(name.replace('/', '.'));
    }

    public static byte[] patch(String name, byte[] bytes, ClassLoader loader) {
        if (!TARGET.equals(name.replace('/', '.'))) {
            return bytes;
        }
        gameLoader = loader;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        for (MethodNode method : node.methods) {
            if (("register".equals(method.name) && DESCRIPTOR.equals(method.desc))) {
                return bytes;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "register",
                DESCRIPTOR, "<T::Lnet/minecraft/advancements/CriterionTrigger;>(TT;)TT;", null);
        method.maxStack = 1;
        method.maxLocals = 1;
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SELF, "register",
                "(Ljava/lang/Object;)Ljava/lang/Object;", false));
        method.instructions.add(new TypeInsnNode(Opcodes.CHECKCAST, "net/minecraft/advancements/CriterionTrigger"));
        method.instructions.add(new org.objectweb.asm.tree.InsnNode(Opcodes.ARETURN));
        node.methods.add(method);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        System.out.println("[Puzzle] compat: CriteriaTriggers.register(CriterionTrigger) restored");
        return writer.toByteArray();
    }

    /** Registers the trigger under its own id, unfreezing the registry for the duration. */
    public static Object register(Object trigger) {
        try {
            ClassLoader loader = gameLoader;
            if (loader == null) {
                return trigger;
            }
            Object id = triggerId(trigger);
            if (id == null) {
                return trigger;
            }
            Class<?> builtIn = Class.forName("net.minecraft.core.registries.BuiltInRegistries", true, loader);
            Object registry = builtIn.getField("TRIGGER_TYPES").get(null);
            java.lang.reflect.Method register = registry.getClass().getMethod("register",
                    Class.forName("net.minecraft.resources.ResourceLocation", true, loader), Object.class);
            register.setAccessible(true);
            java.lang.reflect.Field frozen = registry.getClass().getDeclaredField("frozen");
            frozen.setAccessible(true);
            boolean wasFrozen = frozen.getBoolean(registry);
            frozen.setBoolean(registry, false);
            try {
                register.invoke(registry, id, trigger);
            } finally {
                frozen.setBoolean(registry, wasFrozen);
            }
        } catch (Throwable failure) {
            System.out.println("[Puzzle] CriteriaTriggers.register failed: " + failure);
        }
        return trigger;
    }

    private static Object triggerId(Object trigger) {
        for (String name : new String[] {"getId", "method_794"}) {
            try {
                java.lang.reflect.Method method = trigger.getClass().getMethod(name);
                method.setAccessible(true);
                Object value = method.invoke(trigger);
                if (value != null) {
                    return value;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }
}
